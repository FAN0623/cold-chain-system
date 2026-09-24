package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 运输订单（运输品类核心单据，岗位驱动全生命周期）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_transport_order")
public class TransportOrder extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String categoryCode;

    private String orderNo;

    private String goodsName;

    private Integer goodsQty;

    /** 要求温区（空则取品类默认） */
    private Double minTemp;

    private Double maxTemp;

    private String source;

    private String destination;

    private Double sourceLng;

    private Double sourceLat;

    private Double destLng;

    private Double destLat;

    private Long driverId;

    private String driverName;

    private String vehicleNo;

    private Long deviceId;

    private LocalDateTime planStart;

    private LocalDateTime planEnd;

    private LocalDateTime actualStart;

    private LocalDateTime actualEnd;

    /** 0待调度 / 1待发运 / 2运输中 / 3已完成 / 4异常 */
    private Integer status;

    /** 全程温度是否达标 */
    private Integer tempOk;

    private String remark;
}
