package com.coldchain.base.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 实时监控行：设备 + 最新温度 + 温控状态
 */
@Data
public class LiveDeviceVO implements Serializable {

    private Long deviceId;

    private String deviceCode;

    private String deviceName;

    private String deviceType;

    private Double minTemp;

    private Double maxTemp;

    /** 最新温度（无数据为 null） */
    private Double temp;

    /** 采集时间 */
    private LocalDateTime collectTime;

    /** 设备状态：1启用 / 0停用 / 2维修 */
    private Integer status;

    /** 温控状态：1正常 / 0超温 / 2离线 */
    private Integer tempStatus;

    /** 活动预警等级（无则 null） */
    private String warnLevel;
}
