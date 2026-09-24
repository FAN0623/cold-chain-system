package com.coldchain.drug.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 温度偏差（登记 → 评估 → 措施闭环）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_temperature_deviation")
public class TemperatureDeviation extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private Long batchId;

    private Long deviceId;

    private LocalDateTime happenTime;

    private Double minTemp;

    private Double maxTemp;

    /** 持续时间(分钟) */
    private Integer durationMin;

    /** MINOR轻微/MAJOR严重/CRITICAL重大 */
    private String level;

    /** 0待评估/1已评估/2已关闭 */
    private Integer status;

    /** 纠正与预防措施 */
    private String measure;

    private String remark;
}
