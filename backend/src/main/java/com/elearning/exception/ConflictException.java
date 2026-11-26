package com.elearning.exception;

import org.springframework.http.HttpStatus;

/** The action conflicts with existing data, e.g. enrolling twice in the same course. HTTP 409. */
public class ConflictException extends AppException {

    public ConflictException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
