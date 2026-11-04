package com.HimalayanAuto.CFMoto.exception;

/**
 * Base business exception. Thrown when a business rule is violated
 * (e.g., trying to sell a motorcycle that is already SOLD).
 *
 * Mapped to HTTP 400 by GlobalExceptionHandler.
 */
public class BusinessException extends RuntimeException {

    private final String code;

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
