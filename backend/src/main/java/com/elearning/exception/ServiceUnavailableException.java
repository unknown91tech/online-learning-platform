package com.elearning.exception;

import org.springframework.http.HttpStatus;

/** An outside service we depend on (the AI provider) is not set up, down or too slow. HTTP 503. */
public class ServiceUnavailableException extends AppException {

    public ServiceUnavailableException(String message) {
        super(message);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.SERVICE_UNAVAILABLE;
    }
}
