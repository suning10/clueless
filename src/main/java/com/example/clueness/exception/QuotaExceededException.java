package com.example.clueness.exception;

public class QuotaExceededException extends RuntimeException {

    public QuotaExceededException(String message, Throwable cause) {
        super(message, cause);
    }
}
