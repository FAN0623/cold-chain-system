package com.coldchain.drug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 冷链验证报告（编制 → 质量负责人审批 → 生效）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_validation_report")
public class ValidationReport extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private String reportNo;

    /** TEMPERATURE温度/DEVICE设备/TRANSPORT运输验证 */
    private String reportType;

    private Long deviceId;

    private Long batchId;

    private String scopeDesc;

    private String content;

    /** PENDING/QUALIFIED合格/UNQUALIFIED不合格 */
    private String conclusion;

    /** 0待审批/1已批准/2已驳回 */
    private Integer auditStatus;

    private String approver;

    private LocalDateTime approveTime;

    private String remark;
}
