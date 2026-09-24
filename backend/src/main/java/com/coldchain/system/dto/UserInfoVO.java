package com.coldchain.system.dto;

import lombok.Data;

import java.util.List;
import java.util.Set;

/**
 * 登录用户信息（/api/auth/me 返回）
 */
@Data
public class UserInfoVO {

    private Long id;
    private String username;
    private String realName;
    /** 角色编码列表 */
    private List<String> roles;
    /** 权限点集合（按钮级） */
    private Set<String> perms;
    /** 前端动态路由（目录+菜单树） */
    private List<RouterVO> routers;
}
