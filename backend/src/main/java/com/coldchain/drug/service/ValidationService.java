package com.coldchain.drug.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.coldchain.common.BusinessException;
import com.coldchain.common.PageResult;
import com.coldchain.common.ResultCode;
import com.coldchain.drug.entity.ValidationReport;
import com.coldchain.drug.mapper.ValidationReportMapper;
import com.coldchain.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 冷链验证报告服务：CRUD + 审批闭环（质量负责人批准/驳回 → 生效）
 */
@Service
@RequiredArgsConstructor
public class ValidationService {

    private final ValidationReportMapper reportMapper;

    public PageResult<ValidationReport> page(int current, int size, String keyword, Integer auditStatus, String reportType) {
        Page<ValidationReport> page = new Page<>(current, size);
        LambdaQueryWrapper<ValidationReport> wrapper = new LambdaQueryWrapper<>();
        if (auditStatus != null) {
            wrapper.eq(ValidationReport::getAuditStatus, auditStatus);
        }
        if (StringUtils.hasText(reportType)) {
            wrapper.eq(ValidationReport::getReportType, reportType);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(ValidationReport::getReportNo, keyword)
                    .or().like(ValidationReport::getScopeDesc, keyword));
        }
        wrapper.orderByDesc(ValidationReport::getCreateTime);
        return PageResult.of(reportMapper.selectPage(page, wrapper));
    }

    @Transactional
    public void create(ValidationReport report) {
        report.setCategoryCode("drug");
        report.setReportNo(generateReportNo());
        if (report.getReportType() == null) {
            report.setReportType("TEMPERATURE");
        }
        if (report.getConclusion() == null) {
            report.setConclusion("PENDING");
        }
        report.setAuditStatus(0); // 待审批
        reportMapper.insert(report);
    }

    /** 审批：批准/驳回 */
    @Transactional
    public void approve(Long id, int pass, String remark) {
        ValidationReport exist = reportMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(ResultCode.DATA_NOT_FOUND, "报告不存在");
        }
        if (exist.getAuditStatus() == 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该报告已批准，不可重复审批");
        }
        ValidationReport update = new ValidationReport();
        update.setId(id);
        update.setAuditStatus(pass == 1 ? 1 : 2);
        update.setApprover(SecurityUtils.getRealName());
        update.setApproveTime(LocalDateTime.now());
        if (pass == 1 && "PENDING".equals(exist.getConclusion())) {
            update.setConclusion("QUALIFIED");
        }
        if (StringUtils.hasText(remark)) {
            update.setRemark(remark);
        }
        reportMapper.updateById(update);
    }

    @Transactional
    public void delete(Long id) {
        reportMapper.deleteById(id);
    }

    private String generateReportNo() {
        return "VDR" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%02d", ThreadLocalRandom.current().nextInt(100));
    }
}
