package com.coldchain.food.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 食品产地（M3 食品溯源域）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_origin_base")
public class OriginBase extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private String originCode;

    private String originName;

    private String province;

    private String city;

    private String address;

    private String contact;

    /** 1启用/0停用 */
    private Integer status;

    private String remark;
}
