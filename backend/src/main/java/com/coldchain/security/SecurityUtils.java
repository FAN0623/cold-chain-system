package com.coldchain.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户工具
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser getLoginUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser;
        }
        return null;
    }

    public static Long getUserId() {
        LoginUser user = getLoginUser();
        return user == null ? null : user.getUserId();
    }

    /**
     * 匿名/无登录上下文时返回 null，供审计填充等场景使用
     */
    public static Long getUserIdOrNull() {
        return getUserId();
    }

    /** 当前登录用户姓名（用于检查人/审批人等展示字段） */
    public static String getRealName() {
        LoginUser user = getLoginUser();
        return user == null ? null : user.getRealName();
    }

    public static boolean hasPerm(String perm) {
        LoginUser user = getLoginUser();
        return user != null && user.getPerms() != null && user.getPerms().contains(perm);
    }
}
