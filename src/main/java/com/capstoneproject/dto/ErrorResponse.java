package com.capstoneproject.dto;

public record ErrorResponse(
    String error,
    String detail
) {
    public ErrorResponse(String error) {
        this(error, null);
    }
}
