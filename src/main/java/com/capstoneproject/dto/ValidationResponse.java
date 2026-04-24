package com.capstoneproject.dto;

public class ValidationResponse {

    private final String message;
    private final boolean valid;

    public ValidationResponse(String message, boolean valid) {
        this.message = message;
        this.valid = valid;
    }

    public String getMessage() {
        return message;
    }

    public boolean isValid() {
        return valid;
    }
}
