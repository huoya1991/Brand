package com.lxj.brandcollateral.common.api;

import org.slf4j.MDC;

/**
 * 统一响应结构，前端按 code 判断结果，traceId 用于跨端排查。
 */
public record R<T>(String code, String message, T data, String traceId) {

    public static <T> R<T> ok(T data) {
        return new R<>(ErrorCode.SUCCESS.name(), "操作成功", data, MDC.get("traceId"));
    }

    public static R<Void> ok() {
        return ok(null);
    }

    public static <T> R<T> fail(ErrorCode errorCode, String message) {
        return new R<>(errorCode.name(), message, null, MDC.get("traceId"));
    }
}
