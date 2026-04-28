package com.capstoneproject.exception;

public class SsnEncryptionException extends RuntimeException {

    public SsnEncryptionException(String message) {
        super(message);
    }

    public SsnEncryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
