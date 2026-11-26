package com.elearning.exception;

import org.springframework.http.HttpStatus;

/** Input or business-rule violation, e.g. a deadline outside the course dates. HTTP 400. */
public class ValidationException extends AppException {

    public ValidationException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.BAD_REQUEST;
    }
}
