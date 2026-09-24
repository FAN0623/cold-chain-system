package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 温度记录（大表，按月归档；biz_type+biz_id 关联任意品类单据）
 */
@Data
@TableName("t_temp_record")
public class TempRecord implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private Long deviceId;

    private String deviceCode;

    /** DEVICE / ORDER / BATCH */
    private String bizType;

    private Long bizId;

    private Double tempValue;

    private LocalDateTime collectTime;

    private LocalDateTime createTime;
}
