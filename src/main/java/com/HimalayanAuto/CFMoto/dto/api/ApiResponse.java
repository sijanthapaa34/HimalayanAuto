package com.HimalayanAuto.CFMoto.dto.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Standard API response wrapper. All controller endpoints return this shape.
 *
 * Success:  { "success": true, "data": {...}, "timestamp": "..." }
 * Error:    { "success": false, "error": { "code": "...", "message": "...", "field": "..." }, "timestamp": "..." }
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private Boolean success;
    private T data;
    private ErrorDetail error;
    private Instant timestamp;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorDetail {
        private int status;
        private String code;
        private String message;
        private String field;
        private String details;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> ok() {
        return ApiResponse.<T>builder()
                .success(true)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> created(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> error(int status, String code, String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorDetail.builder().status(status).code(code).message(message).build())
                .timestamp(Instant.now())
                .build();
    }

    public static <T> ApiResponse<T> error(int status, String code, String message, String field) {
        return ApiResponse.<T>builder()
                .success(false)
                .error(ErrorDetail.builder().status(status).code(code).message(message).field(field).build())
                .timestamp(Instant.now())
                .build();
    }
}
