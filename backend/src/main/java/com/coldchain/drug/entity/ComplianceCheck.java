package com.coldchain.drug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 药品合规检查单（自动温控判定 + 人工确认）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_compliance_check")
public class ComplianceCheck extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private Long batchId;

    private String batchNo;

    /** STORAGE入库/OUT出库/TRANSPORT运输 */
    private String checkType;

    /** 温控自动判定：1通过/0不通过/null未判定 */
    private Integer tempPass;

    /** 检查项明细 */
    private String items;

    /** 0待确认/1合规/2不合规 */
    private Integer result;

    private String checker;

    private LocalDateTime checkTime;

    private String remark;
}
