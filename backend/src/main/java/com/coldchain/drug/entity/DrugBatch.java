package com.coldchain.drug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 药品批次（M2 药品合规域）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_drug_batch")
public class DrugBatch extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 品类编码 = drug */
    private String categoryCode;

    /** 批号 */
    private String batchNo;

    private String drugName;

    private String specification;

    private String producer;

    private LocalDate produceDate;

    /** 有效期至 */
    private LocalDate expireDate;

    /** 要求温区 */
    private Double minTemp;

    private Double maxTemp;

    private Integer quantity;

    private String unit;

    private String storageLocation;

    /** 0在库/1已发货/2已售罄/3已过期/4已销毁 */
    private Integer status;

    private String remark;
}
