package com.coldchain.drug.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.base.entity.TempRecord;
import com.coldchain.base.mapper.TempRecordMapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.drug.entity.ComplianceCheck;
import com.coldchain.drug.entity.DrugBatch;
import com.coldchain.drug.mapper.ComplianceCheckMapper;
import com.coldchain.drug.mapper.DrugBatchMapper;
import com.coldchain.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 合规检查服务：检查单 + 温控自动判定（基于最近 24h 品类温控）+ 人工确认
 */
@Service
@RequiredArgsConstructor
public class ComplianceService {

    private final ComplianceCheckMapper checkMapper;
    private final DrugBatchMapper drugBatchMapper;
    private final TempRecordMapper tempRecordMapper;

    public PageResult<ComplianceCheck> page(int current, int size, String batchNo, String checkType, Integer result) {
        Page<ComplianceCheck> page = new Page<>(current, size);
        LambdaQueryWrapper<ComplianceCheck> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(batchNo)) {
            wrapper.eq(ComplianceCheck::getBatchNo, batchNo);
        }
        if (StringUtils.hasText(checkType)) {
            wrapper.eq(ComplianceCheck::getCheckType, checkType);
        }
        if (result != null) {
            wrapper.eq(ComplianceCheck::getResult, result);
        }
        wrapper.orderByDesc(ComplianceCheck::getCreateTime);
        return PageResult.of(checkMapper.selectPage(page, wrapper));
    }

    /** 新建检查单并自动判定温控 */
    @Transactional
    public ComplianceCheck create(ComplianceCheck check) {
        DrugBatch batch = drugBatchMapper.selectById(check.getBatchId());
        if (batch == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "批次不存在");
        }
        check.setCategoryCode("drug");
        check.setBatchNo(batch.getBatchNo());
        // 自动判定：最近 120 条品类温控是否在批次温区内
        List<TempRecord> records = tempRecordMapper.selectList(new LambdaQueryWrapper<TempRecord>()
                .eq(TempRecord::getCategoryCode, "drug")
                .orderByDesc(TempRecord::getCollectTime)
                .last("LIMIT 120"));
        double min = batch.getMinTemp() != null ? batch.getMinTemp() : 2.0;
        double max = batch.getMaxTemp() != null ? batch.getMaxTemp() : 8.0;
        int pass = 1;
        if (!records.isEmpty()) {
            for (TempRecord r : records) {
                double v = r.getTempValue();
                if (v < min || v > max) {
                    pass = 0;
                    break;
                }
            }
        }
        check.setTempPass(pass);
        check.setResult(0); // 待确认
        if (check.getCheckType() == null) {
            check.setCheckType("STORAGE");
        }
        if (StringUtils.hasText(check.getChecker())) {
            check.setChecker(check.getChecker());
        } else {
            check.setChecker(SecurityUtils.getRealName());
        }
        check.setCheckTime(LocalDateTime.now());
        checkMapper.insert(check);
        return check;
    }

    /** 人工确认：合规/不合规 */
    @Transactional
    public void confirm(Long id, Integer result, String remark) {
        ComplianceCheck exist = checkMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "检查单不存在");
        }
        if (result == null || (result != 1 && result != 2)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "确认结果须为 1合规/2不合规");
        }
        ComplianceCheck update = new ComplianceCheck();
        update.setId(id);
        update.setResult(result);
        update.setRemark(remark);
        checkMapper.updateById(update);
    }
}
