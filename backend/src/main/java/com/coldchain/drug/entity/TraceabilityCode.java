package com.coldchain.drug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 电子追溯码（一药一码，扫码可溯源）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_traceability_code")
public class TraceabilityCode extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private Long batchId;

    private String batchNo;

    /** 追溯码 */
    private String code;

    /** 0未激活/1流通中/2已核销/3异常 */
    private Integer status;

    private Integer scanCount;

    private LocalDateTime lastScanTime;

    private String remark;
}
