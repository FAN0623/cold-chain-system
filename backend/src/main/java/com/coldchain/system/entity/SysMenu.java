package com.coldchain.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.coldchain.common.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统菜单（目录/菜单/按钮 三级，带品类与前端路由）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_menu")
public class SysMenu extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long parentId;

    private String menuName;

    /** 前端路由路径 */
    private String path;

    /** 前端组件路径，如 monitor/device/index */
    private String component;

    /** 类型：1 目录 / 2 菜单 / 3 按钮 */
    private Integer menuType;

    /** 权限标识，如 system:user:add */
    private String perms;

    private String icon;

    private Integer sort;

    /** 是否显示：1 显示 / 0 隐藏 */
    private Integer visible;

    /** 状态：0 停用 / 1 启用 */
    private Integer status;

    /** 归属品类编码，null 为公共菜单 */
    private String categoryCode;
}
