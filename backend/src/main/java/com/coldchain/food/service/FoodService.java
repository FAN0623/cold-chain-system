package com.coldchain.food.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.food.entity.FoodBatch;
import com.coldchain.food.entity.LogisticsNode;
import com.coldchain.food.entity.OriginBase;
import com.coldchain.food.mapper.FoodBatchMapper;
import com.coldchain.food.mapper.LogisticsNodeMapper;
import com.coldchain.food.mapper.OriginBaseMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 食品批次服务：CRUD + 追溯链组装 + 断链检查
 */
@Service
@RequiredArgsConstructor
public class FoodService {

    private final FoodBatchMapper foodBatchMapper;
    private final OriginBaseMapper originMapper;
    private final LogisticsNodeMapper nodeMapper;

    public PageResult<FoodBatch> page(int current, int size, String keyword, Integer status) {
        Page<FoodBatch> page = new Page<>(current, size);
        LambdaQueryWrapper<FoodBatch> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FoodBatch::getCategoryCode, "food");
        if (status != null) {
            wrapper.eq(FoodBatch::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(FoodBatch::getBatchNo, keyword)
                    .or().like(FoodBatch::getFoodName, keyword));
        }
        wrapper.orderByDesc(FoodBatch::getCreateTime);
        return PageResult.of(foodBatchMapper.selectPage(page, wrapper));
    }

    public FoodBatch detail(Long id) {
        return foodBatchMapper.selectById(id);
    }

    /**
     * 追溯链组装：批次 → 产地 → 物流节点（按 sort）
     * 断链检查：产地停用 或 任一节点停用 → 链路不完整
     */
    public Map<String, Object> traceChain(String batchNo) {
        Map<String, Object> result = new HashMap<>();
        FoodBatch batch = foodBatchMapper.selectOne(new LambdaQueryWrapper<FoodBatch>()
                .eq(FoodBatch::getBatchNo, batchNo));
        if (batch == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "未查询到该批次，请核对溯源码");
        }
        result.put("batch", batch);
        OriginBase origin = batch.getOriginId() == null ? null : originMapper.selectById(batch.getOriginId());
        result.put("origin", origin);
        List<LogisticsNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<LogisticsNode>()
                .orderByAsc(LogisticsNode::getSort));
        result.put("nodes", nodes);
        // 断链检查
        String broken = null;
        if (origin == null || origin.getStatus() == null || origin.getStatus() == 0) {
            broken = "产地信息缺失或停用";
        } else {
            for (LogisticsNode node : nodes) {
                if (node.getStatus() == null || node.getStatus() == 0) {
                    broken = "节点停用：" + node.getNodeName();
                    break;
                }
            }
        }
        result.put("broken", broken);
        result.put("chainComplete", broken == null);
        return result;
    }

    @Transactional
    public void create(FoodBatch batch) {
        batch.setCategoryCode("food");
        if (!StringUtils.hasText(batch.getBatchNo())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "批次号必填");
        }
        if (batch.getStatus() == null) {
            batch.setStatus(0);
        }
        foodBatchMapper.insert(batch);
    }

    @Transactional
    public void update(FoodBatch batch) {
        FoodBatch exist = foodBatchMapper.selectById(batch.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "批次不存在");
        }
        batch.setBatchNo(null);
        foodBatchMapper.updateById(batch);
    }

    @Transactional
    public void delete(Long id) {
        foodBatchMapper.deleteById(id);
    }

    /** 溯源报表：覆盖率 / 完整率 / 终端接入 / 扫码次数 */
    public Map<String, Object> report() {
        Map<String, Object> result = new HashMap<>();
        List<FoodBatch> batches = foodBatchMapper.selectList(new LambdaQueryWrapper<FoodBatch>()
                .eq(FoodBatch::getCategoryCode, "food"));
        int total = batches.size();
        int withOrigin = 0;
        int chainComplete = 0;
        List<LogisticsNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<LogisticsNode>()
                .orderByAsc(LogisticsNode::getSort));
        for (FoodBatch batch : batches) {
            boolean okOrigin = batch.getOriginId() != null;
            if (okOrigin) {
                OriginBase origin = originMapper.selectById(batch.getOriginId());
                okOrigin = origin != null && origin.getStatus() != null && origin.getStatus() == 1;
            }
            if (okOrigin) {
                withOrigin++;
            }
            boolean complete = okOrigin;
            for (LogisticsNode node : nodes) {
                if (node.getStatus() == null || node.getStatus() == 0) {
                    complete = false;
                    break;
                }
            }
            if (complete) {
                chainComplete++;
            }
        }
        result.put("batchTotal", total);
        result.put("withOrigin", withOrigin);
        result.put("chainComplete", chainComplete);
        result.put("originCoverage", total == 0 ? 0 : Math.round(withOrigin * 100.0 / total));
        result.put("chainRate", total == 0 ? 0 : Math.round(chainComplete * 100.0 / total));
        result.put("nodeTotal", nodes.size());
        result.put("nodeEnabled", (int) nodes.stream().filter(n -> n.getStatus() != null && n.getStatus() == 1).count());
        return result;
    }
}
