package com.capstoneproject.exception;

public class TaxComputationException extends RuntimeException {

    public TaxComputationException(String message) {
        super(message);
    }

    public TaxComputationException(String message, Throwable cause) {
        super(message, cause);
    }
}
