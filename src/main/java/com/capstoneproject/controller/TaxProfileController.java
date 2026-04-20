package com.capstoneproject.controller;

import com.capstoneproject.dto.CreateTaxProfileRequest;
import com.capstoneproject.dto.ApiErrorResponse;
import com.capstoneproject.dto.TaxProfileResponse;
import com.capstoneproject.exception.DuplicateProfileException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.service.TaxProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.logging.Level;
import java.util.logging.Logger;

@RestController
@RequestMapping("/api/v1/profiles")
public class TaxProfileController {

    private static final Logger LOGGER = Logger.getLogger(TaxProfileController.class.getName());

    private final TaxProfileService taxProfileService;

    public TaxProfileController(TaxProfileService taxProfileService) {
        this.taxProfileService = taxProfileService;
    }

    @PostMapping
    public ResponseEntity<?> createTaxProfile(
            @RequestBody CreateTaxProfileRequest request) {
        try {
            TaxProfileResponse response = taxProfileService.createTaxProfile(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (ValidationException e) {
            LOGGER.log(Level.WARNING, "Validation error creating tax profile: {0}", e.getMessage());
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.BAD_REQUEST.value(), "Validation Error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        } catch (DuplicateProfileException e) {
            LOGGER.log(Level.WARNING, "Duplicate profile error: {0}", e.getMessage());
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.CONFLICT.value(), "Duplicate Profile", e.getMessage());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error creating tax profile", e);
            ApiErrorResponse errorResponse = new ApiErrorResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR.value(), "Internal Server Error",
                    "An unexpected error occurred. Please try again later.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }
}
