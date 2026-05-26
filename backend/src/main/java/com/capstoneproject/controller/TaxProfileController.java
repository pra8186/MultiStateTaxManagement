package com.capstoneproject.controller;

import com.capstoneproject.dto.ApiErrorResponse;
import com.capstoneproject.dto.CreateMyTaxProfileRequest;
import com.capstoneproject.dto.CreateTaxProfileRequest;
import com.capstoneproject.dto.StateOption;
import com.capstoneproject.dto.TaxProfileResponse;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.exception.AuthFailedException;
import com.capstoneproject.exception.DuplicateProfileException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.service.TaxProfileService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;

@RestController
@RequestMapping("/api/v1/profiles")
public class TaxProfileController {

    private static final java.util.logging.Logger LOGGER =
            java.util.logging.Logger.getLogger(TaxProfileController.class.getName());
    private static final Logger log = LoggerFactory.getLogger(TaxProfileController.class);

    private final TaxProfileService taxProfileService;
    private final StateRepository stateRepository;

    public TaxProfileController(TaxProfileService taxProfileService,
                                StateRepository stateRepository) {
        this.taxProfileService = taxProfileService;
        this.stateRepository = stateRepository;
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

    @GetMapping("/states")
    public ResponseEntity<List<StateOption>> listStates() {
        List<StateOption> states = stateRepository.findAll().stream()
                .map(s -> new StateOption(s.getStateCode(), s.getStateName()))
                .sorted(Comparator.comparing(StateOption::stateName))
                .toList();
        return ResponseEntity.ok(states);
    }

    @GetMapping("/me/latest")
    public ResponseEntity<TaxProfileResponse> getMyLatestProfile() {
        UUID userId = currentUserId();
        return taxProfileService.findLatestForUser(userId)
                .map(profile -> ResponseEntity.ok(taxProfileService.toResponse(profile, "")))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping("/me")
    public ResponseEntity<TaxProfileResponse> createMyProfile(
            @Valid @RequestBody CreateMyTaxProfileRequest request) {
        UUID userId = currentUserId();
        TaxProfile profile = taxProfileService.createForUser(userId, request);
        log.info("Tax profile created for userId={} profileId={}", userId, profile.getProfileId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(taxProfileService.toResponse(profile, "Tax profile created"));
    }

    @GetMapping("/edit_profile")
    public ResponseEntity<Void> editProfile(@RequestParam("userId") UUID userId) {
        taxProfileService.assertEditProfileAllowed(userId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/update_profile")
    public ResponseEntity<TaxProfileResponse> updateProfile(
            @Valid @RequestBody CreateMyTaxProfileRequest request) {
        TaxProfile profile = taxProfileService.updateProfileForCurrentUser(request);
        log.info("Tax profile updated for userId={} profileId={} taxYear={}",
                profile.getUser().getUserId(), profile.getProfileId(), profile.getTaxYear());
        return ResponseEntity.ok(
                taxProfileService.toResponse(profile, "Tax profile saved"));
    }

    private UUID currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID userId)) {
            throw new AuthFailedException("Not authenticated");
        }
        return userId;
    }
}