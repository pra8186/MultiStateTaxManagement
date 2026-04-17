package com.capstoneproject.exception;

import java.util.UUID;

public class TaxProfileNotFoundException extends RuntimeException {

    private final UUID profileId;

    public TaxProfileNotFoundException(UUID profileId) {
        super("Tax profile not found: " + profileId);
        this.profileId = profileId;
    }

    public TaxProfileNotFoundException(UUID profileId, Throwable cause) {
        super("Tax profile not found: " + profileId, cause);
        this.profileId = profileId;
    }

    public UUID getProfileId() {
        return profileId;
    }
}
