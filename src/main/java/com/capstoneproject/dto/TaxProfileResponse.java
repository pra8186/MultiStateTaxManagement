package com.capstoneproject.dto;

import java.util.UUID;

public class TaxProfileResponse {

    private String message;
    private UUID userId;
    private String firstName;
    private String lastName;
    private String email;
    private UUID profileId;
    private String homeStateCode;
    private String homeStateName;
    private int taxYear;
    private String filingStatus;
    private int dependentCount;

    public TaxProfileResponse() {
    }

    public TaxProfileResponse(String message) {
        this.message = message;
    }

    public TaxProfileResponse(String message, UUID userId, String firstName, String lastName,
                              String email, UUID profileId, String homeStateCode,
                              String homeStateName, int taxYear, String filingStatus,
                              int dependentCount) {
        this.message = message;
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.profileId = profileId;
        this.homeStateCode = homeStateCode;
        this.homeStateName = homeStateName;
        this.taxYear = taxYear;
        this.filingStatus = filingStatus;
        this.dependentCount = dependentCount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public UUID getProfileId() {
        return profileId;
    }

    public void setProfileId(UUID profileId) {
        this.profileId = profileId;
    }

    public String getHomeStateCode() {
        return homeStateCode;
    }

    public void setHomeStateCode(String homeStateCode) {
        this.homeStateCode = homeStateCode;
    }

    public String getHomeStateName() {
        return homeStateName;
    }

    public void setHomeStateName(String homeStateName) {
        this.homeStateName = homeStateName;
    }

    public int getTaxYear() {
        return taxYear;
    }

    public void setTaxYear(int taxYear) {
        this.taxYear = taxYear;
    }

    public String getFilingStatus() {
        return filingStatus;
    }

    public void setFilingStatus(String filingStatus) {
        this.filingStatus = filingStatus;
    }

    public int getDependentCount() {
        return dependentCount;
    }

    public void setDependentCount(int dependentCount) {
        this.dependentCount = dependentCount;
    }
}
