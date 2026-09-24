package com.coldchain.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 品类配置（扩容核心：新增品类 = 此表一条记录 + 品类模块）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("t_category")
public class SysCategory extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 品类编码，如 transport / drug / food */
    private String categoryCode;

    private String categoryName;

    /** 启用：1 启用 / 0 停用（停用后菜单、设备、数据隐藏） */
    private Integer enabled;

    /** 默认最低温度 */
    private Double defaultMinTemp;

    /** 默认最高温度 */
    private Double defaultMaxTemp;

    /** 品类默认预警规则（JSON），如 {"durationSec":300,"level":"HIGH"} */
    private String warnDefaults;

    /** 前端路由根路径，如 /monitor */
    private String frontRoute;

    private Integer sort;

    private String remark;
}
