package com.coldchain.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.coldchain.system.entity.SysMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Set;

public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 查询用户权限点集合（按钮级）
     */
    @Select("SELECT DISTINCT m.perms FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND m.perms IS NOT NULL AND m.perms <> '' " +
            "AND m.status = 1 AND m.deleted = 0")
    Set<String> selectPermsByUserId(@Param("userId") Long userId);

    /**
     * 查询用户可见的目录与菜单（动态路由用）
     */
    @Select("SELECT DISTINCT m.* FROM sys_menu m " +
            "INNER JOIN sys_role_menu rm ON m.id = rm.menu_id " +
            "INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId} AND m.menu_type IN (1, 2) " +
            "AND m.status = 1 AND m.visible = 1 AND m.deleted = 0 " +
            "ORDER BY m.parent_id, m.sort")
    List<SysMenu> selectMenusByUserId(@Param("userId") Long userId);
}
