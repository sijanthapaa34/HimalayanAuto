package com.HimalayanAuto.CFMoto.exception;

/**
 * Thrown when a requested entity does not exist.
 * Mapped to HTTP 404 by GlobalExceptionHandler.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String entity, Object id) {
        super(entity + " not found with id: " + id);
    }

    public ResourceNotFoundException(String entity, String field, Object value) {
        super(entity + " not found with " + field + ": " + value);
    }

    public ResourceNotFoundException(String variantNotFound) {
    }
}
