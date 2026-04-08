package com.paytend.l4pc.fx.api;

import java.util.Map;

public record ErrorResponse(ApiError error, TraceInfo trace) {

    public static ErrorResponse of(String code, int httpStatus, String message) {
        return new ErrorResponse(new ApiError(code, httpStatus, message, Map.of()), null);
    }

    public static ErrorResponse of(String code, int httpStatus, String message, String traceId) {
        TraceInfo trace = traceId != null ? new TraceInfo(traceId) : null;
        return new ErrorResponse(new ApiError(code, httpStatus, message, Map.of()), trace);
    }

    public static ErrorResponse of(String code, String message) {
        return of(code, 400, message);
    }

    public record ApiError(String code, int httpStatus, String message, Map<String, Object> details) {
    }

    public record TraceInfo(String traceId) {
    }
}
