package com.cstp.common;

import java.util.Map;

/** 统一响应包装：code 错误码，message 提示，data 数据。 */
public class R<T> {
    private int code;
    private String message;
    private T data;

    public R() {}
    public R(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> R<T> ok(T data) {
        return new R<>(0, "ok", data);
    }

    public static <T> R<T> fail(int code, String message) {
        return new R<>(code, message, null);
    }

    public static <T> R<T> fail(int code, String message, T data) {
        return new R<>(code, message, data);
    }

    /** 字段级错误：data 为 字段名 -> 提示。 */
    public static <T> R<T> fieldFail(Map<String, String> fieldErrors) {
        return new R<>(1001, "字段校验失败", (T) fieldErrors);
    }

    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public T getData() { return data; }
    public void setData(T data) { this.data = data; }
}
