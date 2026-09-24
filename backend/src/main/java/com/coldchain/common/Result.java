package com.coldchain.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一返回体
 */
@Data
public class Result<T> implements Serializable {

    private Integer code;
    private String msg;
    private T data;

    public static <T> Result<T> success() {
        return build(ResultCode.SUCCESS, null);
    }

    public static <T> Result<T> success(T data) {
        return build(ResultCode.SUCCESS, data);
    }

    public static <T> Result<T> success(String msg, T data) {
        Result<T> r = build(ResultCode.SUCCESS, data);
        r.setMsg(msg);
        return r;
    }

    public static <T> Result<T> fail(ResultCode code) {
        return build(code, null);
    }

    public static <T> Result<T> fail(ResultCode code, String msg) {
        Result<T> r = build(code, null);
        r.setMsg(msg);
        return r;
    }

    public static <T> Result<T> fail(Integer code, String msg) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMsg(msg);
        return r;
    }

    private static <T> Result<T> build(ResultCode code, T data) {
        Result<T> r = new Result<>();
        r.setCode(code.getCode());
        r.setMsg(code.getMsg());
        r.setData(data);
        return r;
    }
}
