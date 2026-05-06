package com.capstoneproject.exception;

import java.util.Optional;
import java.util.UUID;

public class TaxProfileNotFoundException extends RuntimeException {

    private final UUID profileId;

    public TaxProfileNotFoundException(UUID profileId) {
        super("Tax profile not found: " + profileId);
        this.profileId = profileId;
    }

    public TaxProfileNotFoundException(String message) {
        super(message);
        this.profileId = null;
    }

    public TaxProfileNotFoundException(UUID profileId, Throwable cause) {
        super("Tax profile not found: " + profileId, cause);
        this.profileId = profileId;
    }

    public Optional<UUID> getProfileId() {
        return Optional.ofNullable(profileId);
    }
}
