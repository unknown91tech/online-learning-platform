package com.elearning.exception;

import org.springframework.http.HttpStatus;

/** The requested record does not exist. HTTP 404. */
public class NotFoundException extends AppException {

    public NotFoundException(String what, Object id) {
        super(what + " " + id + " not found");
    }

    /** For cases where a plain "X 12 not found" would not help the user. */
    public NotFoundException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
