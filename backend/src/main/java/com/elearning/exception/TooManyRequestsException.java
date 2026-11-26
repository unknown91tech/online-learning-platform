package com.elearning.exception;

import org.springframework.http.HttpStatus;

/** Too many attempts in a short time, e.g. wrong passwords at login. HTTP 429. */
public class TooManyRequestsException extends AppException {

    public TooManyRequestsException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.TOO_MANY_REQUESTS;
    }
}
