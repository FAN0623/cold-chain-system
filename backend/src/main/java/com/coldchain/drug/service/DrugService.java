package com.coldchain.drug.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.base.entity.TempRecord;
import com.coldchain.base.mapper.TempRecordMapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.drug.entity.DrugBatch;
import com.coldchain.drug.mapper.DrugBatchMapper;
import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.mapper.SysCategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 药品批次服务：CRUD + 效期标红 + 品类温控摘要
 */
@Service
@RequiredArgsConstructor
public class DrugService {

    private final DrugBatchMapper drugBatchMapper;
    private final TempRecordMapper tempRecordMapper;
    private final SysCategoryMapper sysCategoryMapper;

    public PageResult<DrugBatch> page(int current, int size, String categoryCode, String keyword, Integer status) {
        Page<DrugBatch> page = new Page<>(current, size);
        LambdaQueryWrapper<DrugBatch> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(categoryCode)) {
            wrapper.eq(DrugBatch::getCategoryCode, categoryCode);
        }
        if (status != null) {
            wrapper.eq(DrugBatch::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(DrugBatch::getBatchNo, keyword)
                    .or().like(DrugBatch::getDrugName, keyword));
        }
        wrapper.orderByDesc(DrugBatch::getCreateTime);
        return PageResult.of(drugBatchMapper.selectPage(page, wrapper));
    }

    public DrugBatch detail(Long id) {
        return drugBatchMapper.selectById(id);
    }

    /** 批次温控摘要（按品类最近 24h 温度统计，评估存放环境是否达标） */
    public Map<String, Object> tempSummary(String categoryCode) {
        Map<String, Object> result = new HashMap<>();
        SysCategory category = sysCategoryMapper.selectOne(
                new LambdaQueryWrapper<SysCategory>().eq(SysCategory::getCategoryCode, categoryCode));
        double min = category != null && category.getDefaultMinTemp() != null ? category.getDefaultMinTemp() : 2.0;
        double max = category != null && category.getDefaultMaxTemp() != null ? category.getDefaultMaxTemp() : 8.0;
        List<TempRecord> records = tempRecordMapper.selectList(new LambdaQueryWrapper<TempRecord>()
                .eq(TempRecord::getCategoryCode, categoryCode)
                .orderByDesc(TempRecord::getCollectTime)
                .last("LIMIT 120"));
        if (records.isEmpty()) {
            result.put("sampleCount", 0);
            result.put("avgTemp", null);
            result.put("minTemp", null);
            result.put("maxTemp", null);
            result.put("overCount", 0);
            result.put("tempOk", 1);
            return result;
        }
        double sum = 0;
        double lo = Double.MAX_VALUE;
        double hi = -Double.MAX_VALUE;
        int over = 0;
        for (TempRecord r : records) {
            double v = r.getTempValue();
            sum += v;
            if (v < lo) lo = v;
            if (v > hi) hi = v;
            if (v < min || v > max) over++;
        }
        result.put("sampleCount", records.size());
        result.put("avgTemp", Math.round(sum / records.size() * 100.0) / 100.0);
        result.put("minTemp", lo);
        result.put("maxTemp", hi);
        result.put("overCount", over);
        result.put("tempOk", over == 0 ? 1 : 0);
        return result;
    }

    /** 效期状态：1正常 / 0临期(90天内) / -1已过期 */
    public int expireState(DrugBatch batch) {
        if (batch.getExpireDate() == null) {
            return 1;
        }
        LocalDate today = LocalDate.now();
        if (batch.getExpireDate().isBefore(today)) {
            return -1;
        }
        return batch.getExpireDate().isBefore(today.plusDays(90)) ? 0 : 1;
    }

    @Transactional
    public void create(DrugBatch batch) {
        if (!StringUtils.hasText(batch.getCategoryCode())) {
            batch.setCategoryCode("drug");
        }
        if (!StringUtils.hasText(batch.getBatchNo())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "批号必填");
        }
        if (batch.getMinTemp() == null || batch.getMaxTemp() == null) {
            SysCategory category = sysCategoryMapper.selectOne(
                    new LambdaQueryWrapper<SysCategory>().eq(SysCategory::getCategoryCode, batch.getCategoryCode()));
            if (category != null) {
                if (batch.getMinTemp() == null) batch.setMinTemp(category.getDefaultMinTemp());
                if (batch.getMaxTemp() == null) batch.setMaxTemp(category.getDefaultMaxTemp());
            }
        }
        if (batch.getStatus() == null) {
            batch.setStatus(0);
        }
        drugBatchMapper.insert(batch);
    }

    @Transactional
    public void update(DrugBatch batch) {
        DrugBatch exist = drugBatchMapper.selectById(batch.getId());
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "批次不存在");
        }
        batch.setBatchNo(null);
        drugBatchMapper.updateById(batch);
    }

    @Transactional
    public void delete(Long id) {
        drugBatchMapper.deleteById(id);
    }
}
