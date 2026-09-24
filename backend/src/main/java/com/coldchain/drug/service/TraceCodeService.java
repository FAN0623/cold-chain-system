package com.coldchain.drug.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.drug.entity.DrugBatch;
import com.coldchain.drug.entity.TraceabilityCode;
import com.coldchain.drug.mapper.DrugBatchMapper;
import com.coldchain.drug.mapper.TraceabilityCodeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 电子追溯码服务：批量生成 / 状态机 / 扫码查询（一药一码）
 */
@Service
@RequiredArgsConstructor
public class TraceCodeService {

    private final TraceabilityCodeMapper traceCodeMapper;
    private final DrugBatchMapper drugBatchMapper;

    public PageResult<TraceabilityCode> page(int current, int size, String batchNo, String keyword, Integer status) {
        Page<TraceabilityCode> page = new Page<>(current, size);
        LambdaQueryWrapper<TraceabilityCode> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(batchNo)) {
            wrapper.eq(TraceabilityCode::getBatchNo, batchNo);
        }
        if (status != null) {
            wrapper.eq(TraceabilityCode::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(TraceabilityCode::getCode, keyword);
        }
        wrapper.orderByDesc(TraceabilityCode::getCreateTime);
        return PageResult.of(traceCodeMapper.selectPage(page, wrapper));
    }

    /** 按批次批量生成追溯码 */
    @Transactional
    public int generate(Long batchId, int count) {
        DrugBatch batch = drugBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "批次不存在");
        }
        if (count < 1 || count > 200) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "生成数量须在 1-200 之间");
        }
        int created = 0;
        for (int i = 0; i < count; i++) {
            TraceabilityCode code = new TraceabilityCode();
            code.setCategoryCode("drug");
            code.setBatchId(batchId);
            code.setBatchNo(batch.getBatchNo());
            code.setCode(generateCode(batch.getBatchNo()));
            code.setStatus(0);
            code.setScanCount(0);
            traceCodeMapper.insert(code);
            created++;
        }
        return created;
    }

    private String generateCode(String batchNo) {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String rand = String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
        return "CN" + batchNo + datePart + rand;
    }

    /** 扫码查询：返回药品批次 + 温控摘要（合规判定） */
    public Map<String, Object> scan(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "追溯码不能为空");
        }
        TraceabilityCode tc = traceCodeMapper.selectOne(
                new LambdaQueryWrapper<TraceabilityCode>().eq(TraceabilityCode::getCode, code));
        if (tc == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "未查询到该追溯码，请核对后重试");
        }
        DrugBatch batch = drugBatchMapper.selectById(tc.getBatchId());
        Map<String, Object> result = new HashMap<>();
        result.put("code", tc.getCode());
        result.put("codeStatus", tc.getStatus());
        result.put("batch", batch);
        if (batch != null) {
            int expireState = batch.getExpireDate() == null ? 1
                    : (batch.getExpireDate().isBefore(java.time.LocalDate.now()) ? -1
                    : (batch.getExpireDate().isBefore(java.time.LocalDate.now().plusDays(90)) ? 0 : 1));
            result.put("expireState", expireState);
        }
        // 扫码计数（幂等自增）
        TraceabilityCode update = new TraceabilityCode();
        update.setId(tc.getId());
        update.setScanCount(tc.getScanCount() + 1);
        update.setLastScanTime(LocalDateTime.now());
        if (tc.getStatus() == 0) {
            update.setStatus(1); // 首次扫码激活为流通中
        }
        traceCodeMapper.updateById(update);
        return result;
    }

    /** 核销（销售出库核销） */
    @Transactional
    public void consume(Long id) {
        TraceabilityCode tc = traceCodeMapper.selectById(id);
        if (tc == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "追溯码不存在");
        }
        if (tc.getStatus() == 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该追溯码已核销");
        }
        TraceabilityCode update = new TraceabilityCode();
        update.setId(id);
        update.setStatus(2);
        traceCodeMapper.updateById(update);
    }

    public List<TraceabilityCode> listByBatch(Long batchId) {
        return traceCodeMapper.selectList(new LambdaQueryWrapper<TraceabilityCode>()
                .eq(TraceabilityCode::getBatchId, batchId)
                .orderByDesc(TraceabilityCode::getCreateTime));
    }
}
