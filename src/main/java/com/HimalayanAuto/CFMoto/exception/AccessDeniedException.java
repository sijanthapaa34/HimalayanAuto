package com.HimalayanAuto.CFMoto.exception;

/**
 * Thrown when a user lacks permission for an action.
 * Mapped to HTTP 403 by GlobalExceptionHandler.
 */
public class AccessDeniedException extends RuntimeException {

    public AccessDeniedException(String message) {
        super(message);
    }
}
