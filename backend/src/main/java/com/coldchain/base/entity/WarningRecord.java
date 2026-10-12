package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 超温预警记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_warning_record")
public class WarningRecord extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private Long deviceId;

    private String deviceCode;

    private Long ruleId;

    private Double tempValue;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer durationSec;

    private String level;

    /** 0待处置 / 1处置中 / 2已关闭 / 3误报 */
    private Integer status;

    /** 是否已发送超温邮件提醒：0否 / 1是 */
    private Integer emailSent;

    /** 邮件发送时间 */
    private LocalDateTime emailSentTime;

    private Long handleBy;

    private String handleName;

    private LocalDateTime handleTime;

    private String remark;
}
