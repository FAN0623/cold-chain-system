package com.coldchain.food.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 物流节点（链路顺序 + 启停影响断链）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_logistics_node")
public class LogisticsNode extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private String nodeCode;

    private String nodeName;

    /** ORIGIN产地/COLD_STORAGE冷库/TRANSIT中转/TERMINAL终端 */
    private String nodeType;

    private String address;

    /** 链路顺序 */
    private Integer sort;

    /** 1启用/0停用 */
    private Integer status;

    private String remark;
}
