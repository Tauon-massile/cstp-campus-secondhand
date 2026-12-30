package com.cstp.common;

import java.util.HashMap;
import java.util.Map;

/** 业务异常：携带错误码、提示与字段级错误。 */
public class BizException extends RuntimeException {
    private final int code;
    private final Map<String, String> fieldErrors;
    private final Object data;

    public BizException(int code, String message) {
        this(code, message, null);
    }

    public BizException(int code, String message, Object data) {
        super(message);
        this.code = code;
        this.fieldErrors = null;
        this.data = data;
    }

    /** 字段级错误（1001）：字段名 -> 提示。 */
    public BizException(Map<String, String> fieldErrors) {
        super("字段校验失败");
        this.code = ErrorCode.FIELD_ERROR;
        this.fieldErrors = fieldErrors;
        this.data = null;
    }

    public static BizException field(String field, String message) {
        Map<String, String> m = new HashMap<>();
        m.put(field, message);
        return new BizException(m);
    }

    public int getCode() { return code; }
    public Map<String, String> getFieldErrors() { return fieldErrors; }
    public Object getData() { return data; }
}
