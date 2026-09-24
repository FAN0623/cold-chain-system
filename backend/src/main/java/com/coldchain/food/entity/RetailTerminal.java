package com.coldchain.food.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 零售终端（接入审批）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_retail_terminal")
public class RetailTerminal extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private String terminalCode;

    private String terminalName;

    private String address;

    private String contact;

    /** 0待接入/1已接入/2已驳回 */
    private Integer auditStatus;

    /** 0停用/1启用 */
    private Integer status;

    private String remark;
}
