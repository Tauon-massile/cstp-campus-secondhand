package com.cstp.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

/** 全局异常：业务异常按错误码映射 HTTP 状态；系统错误统一 4001，不暴露堆栈。 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<R<Object>> handleBiz(BizException e) {
        R<Object> body;
        if (e.getCode() == ErrorCode.FIELD_ERROR && e.getFieldErrors() != null) {
            body = R.fieldFail(e.getFieldErrors());
        } else {
            body = R.fail(e.getCode(), e.getMessage(), e.getData());
        }
        return ResponseEntity.status(ErrorCode.httpStatus(e.getCode())).body(body);
    }

    /** 静态资源不存在：返回 404，不记为服务器错误。 */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<R<Object>> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(404).body(R.fail(1004, "资源不存在"));
    }

    /** 请求参数缺失、类型不匹配或请求体无法解析：按字段校验失败返回 1001/400，不记为服务器错误。 */
    @ExceptionHandler({MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<R<Object>> handleBadRequest(Exception e) {
        String field = null;
        if (e instanceof MissingServletRequestParameterException m) {
            field = m.getParameterName();
        } else if (e instanceof MethodArgumentTypeMismatchException t) {
            field = t.getName();
        }
        R<Object> body = field == null
                ? R.fail(ErrorCode.FIELD_ERROR, "请求参数缺失或格式非法")
                : R.fieldFail(Map.of(field, "参数缺失或格式非法"));
        return ResponseEntity.status(400).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Object>> handleOther(Exception e) {
        log.error("未处理异常", e);
        return ResponseEntity.status(500).body(R.fail(ErrorCode.SERVER_ERROR, "服务器繁忙，请稍后重试"));
    }
}
