package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 预警规则：deviceId 为空 = 品类全局规则，设备级可覆盖
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_warning_rule")
public class WarningRule extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    /** null = 品类全局 */
    private Long deviceId;

    private String ruleName;

    private Double minTemp;

    private Double maxTemp;

    /** 持续超温阈值（秒） */
    private Integer durationSec;

    /** LOW / MEDIUM / HIGH / CRITICAL */
    private String level;

    private Integer status;

    private String remark;
}
