package com.capstoneproject.exception;

public class DuplicateSsnException extends RuntimeException {

    public DuplicateSsnException(String message) {
        super(message);
    }

    public DuplicateSsnException(String message, Throwable cause) {
        super(message, cause);
    }
}