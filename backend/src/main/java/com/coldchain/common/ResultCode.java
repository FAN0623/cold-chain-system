package com.coldchain.common;

import lombok.Getter;

/**
 * 统一错误码
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    ERROR(500, "系统繁忙，请稍后重试"),

    // 业务错误码 1xxx
    LOGIN_FAIL(1001, "用户名或密码错误"),
    LOGIN_LOCKED(1002, "登录失败次数过多，账号已锁定，请稍后再试"),
    USER_DISABLED(1003, "账号已被禁用"),
    REFRESH_INVALID(1004, "登录状态已失效，请重新登录"),
    PASSWORD_WRONG(1005, "原密码不正确"),
    DATA_EXISTS(1006, "数据已存在"),
    DATA_NOT_FOUND(1007, "数据不存在"),
    CATEGORY_DISABLED(1008, "该品类已停用");

    private final Integer code;
    private final String msg;

    ResultCode(Integer code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
