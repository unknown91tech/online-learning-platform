package com.elearning.ai;

/** The AI answered, but not with a usable quiz (broken JSON or wrong shape). The service then retries once. */
public class AiResponseException extends RuntimeException {

    public AiResponseException(String message) {
        super(message);
    }

    public AiResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
