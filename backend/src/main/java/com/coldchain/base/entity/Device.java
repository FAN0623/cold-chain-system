package com.coldchain.base.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 温控设备（公共底座，按品类隔离；温区可覆盖品类默认值）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_device")
public class Device extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 品类编码 */
    private String categoryCode;

    private String deviceCode;

    private String deviceName;

    /** REFRIGERATOR冷藏 / COLD_STORAGE冷库 / VEHICLE车载 */
    private String deviceType;

    /** 设备温区下限，空则取品类默认 */
    private Double minTemp;

    /** 设备温区上限 */
    private Double maxTemp;

    private String location;

    private String vehicleNo;

    /** 1启用 / 0停用 / 2维修 */
    private Integer status;

    /** 是否参与模拟采集 */
    private Integer simEnabled;

    private String remark;
}
