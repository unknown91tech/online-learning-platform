package com.elearning.exception;

import org.springframework.http.HttpStatus;

/** The user is logged in but not allowed to do this, e.g. editing another instructor's course. HTTP 403. */
public class ForbiddenException extends AppException {

    public ForbiddenException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.FORBIDDEN;
    }
}
