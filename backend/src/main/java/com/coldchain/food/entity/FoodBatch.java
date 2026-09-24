package com.coldchain.food.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 食品批次（溯源码 = batchNo）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_food_batch")
public class FoodBatch extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    /** 批次号/溯源码 */
    private String batchNo;

    private String foodName;

    private String specification;

    private String producer;

    private Long originId;

    private LocalDate produceDate;

    private LocalDate expireDate;

    private Integer quantity;

    private String unit;

    /** 0待流通/1流通中/2已售罄/3已下架 */
    private Integer status;

    private String remark;
}
