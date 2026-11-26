package com.elearning.exception;

import org.springframework.http.HttpStatus;

/**
 * Base class of all expected application errors.
 * Each subclass decides which HTTP status it represents (polymorphism),
 * so the GlobalExceptionHandler needs only one handler for all of them.
 */
public abstract class AppException extends RuntimeException {

    protected AppException(String message) {
        super(message);
    }

    public abstract HttpStatus getStatus();
}
