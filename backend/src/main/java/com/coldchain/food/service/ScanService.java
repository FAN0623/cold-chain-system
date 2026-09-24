package com.coldchain.food.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.ResultCode;
import com.coldchain.food.entity.FoodBatch;
import com.coldchain.food.entity.LogisticsNode;
import com.coldchain.food.entity.OriginBase;
import com.coldchain.food.entity.ScanRecord;
import com.coldchain.food.mapper.FoodBatchMapper;
import com.coldchain.food.mapper.LogisticsNodeMapper;
import com.coldchain.food.mapper.OriginBaseMapper;
import com.coldchain.food.mapper.ScanRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消费者扫码溯源（公开接口，免登录）：扫码 → 记录留痕 → 返回全链路
 */
@Service
@RequiredArgsConstructor
public class ScanService {

    private final FoodBatchMapper foodBatchMapper;
    private final OriginBaseMapper originMapper;
    private final LogisticsNodeMapper nodeMapper;
    private final ScanRecordMapper scanRecordMapper;

    @Transactional
    public Map<String, Object> scan(String code, String ip) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "溯源码不能为空");
        }
        FoodBatch batch = foodBatchMapper.selectOne(new LambdaQueryWrapper<FoodBatch>()
                .eq(FoodBatch::getBatchNo, code));
        if (batch == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "未查询到该溯源码对应食品，请核对后重试");
        }
        // 扫码留痕
        ScanRecord record = new ScanRecord();
        record.setCategoryCode("food");
        record.setBatchId(batch.getId());
        record.setScanCode(code);
        record.setIp(ip);
        record.setScanTime(LocalDateTime.now());
        record.setStatus(1);
        scanRecordMapper.insert(record);

        // 组装溯源结果
        Map<String, Object> result = new HashMap<>();
        result.put("batch", batch);
        OriginBase origin = batch.getOriginId() == null ? null : originMapper.selectById(batch.getOriginId());
        result.put("origin", origin);
        List<LogisticsNode> nodes = nodeMapper.selectList(new LambdaQueryWrapper<LogisticsNode>()
                .orderByAsc(LogisticsNode::getSort));
        result.put("nodes", nodes);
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
}
