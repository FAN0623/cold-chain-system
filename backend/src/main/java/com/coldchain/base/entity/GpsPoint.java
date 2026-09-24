package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GPS 轨迹点
 */
@Data
@TableName("t_gps_point")
public class GpsPoint implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long deviceId;

    private Double lng;

    private Double lat;

    /** km/h */
    private Double speed;

    private LocalDateTime recordTime;

    private LocalDateTime createTime;
}
