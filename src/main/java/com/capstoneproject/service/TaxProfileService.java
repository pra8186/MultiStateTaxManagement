package com.capstoneproject.service;

import com.capstoneproject.dto.CreateTaxProfileRequest;
import com.capstoneproject.dto.TaxProfileResponse;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.DuplicateProfileException;
import com.capstoneproject.exception.ValidationException;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepository;
import com.capstoneproject.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

@Service
public class TaxProfileService {

    private static final Logger LOGGER = Logger.getLogger(TaxProfileService.class.getName());

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private static final int MIN_TAX_YEAR = 2000;
    private static final int MAX_TAX_YEAR = 2030;
    private static final String DEFAULT_FILING_STATUS = "SINGLE";
    private static final int DEFAULT_DEPENDENT_COUNT = 0;

    private final UserRepository userRepository;
    private final StateRepository stateRepository;
    private final TaxProfileRepository taxProfileRepository;

    public TaxProfileService(UserRepository userRepository,
                             StateRepository stateRepository,
                             TaxProfileRepository taxProfileRepository) {
        this.userRepository = userRepository;
        this.stateRepository = stateRepository;
        this.taxProfileRepository = taxProfileRepository;
    }

    @Transactional
    public TaxProfileResponse createTaxProfile(CreateTaxProfileRequest request) {
        String firstName = request.getFirstName();
        String lastName = request.getLastName();
        String email = request.getEmail();
        String homeStateName = request.getHomeState();
        int taxYear = request.getTaxYear();
        String filingStatus = request.getFilingStatus();
        Integer dependentCount = request.getDependentCount();

        String resolvedFilingStatus = (filingStatus == null || filingStatus.trim().isEmpty())
                ? DEFAULT_FILING_STATUS : filingStatus.trim().toUpperCase();
        int resolvedDependentCount = (dependentCount == null) ? DEFAULT_DEPENDENT_COUNT : dependentCount;

        validateFirstName(firstName);
        validateLastName(lastName);
        validateEmail(email);
        validateEmailUnique(email);
        validateStateName(homeStateName);
        validateFilingStatus(resolvedFilingStatus);
        validateTaxYear(taxYear);
        validateDependentCount(resolvedDependentCount);

        State state = lookupState(homeStateName);
        FilingStatus status = FilingStatus.valueOf(resolvedFilingStatus);

        String passwordHash = "placeholder_hash_" + UUID.randomUUID();
        String ssnEncrypted = "placeholder_ssn_" + UUID.randomUUID();
        User user = new User(email, passwordHash, firstName, lastName, ssnEncrypted);
        user = userRepository.save(user);

        validateNoDuplicateProfile(user, taxYear);

        TaxProfile taxProfile = new TaxProfile(user, state, taxYear, status);
        taxProfile.setDependentCount(resolvedDependentCount);
        taxProfile = taxProfileRepository.save(taxProfile);

        LOGGER.log(Level.INFO, "Tax profile created successfully for user: {0}", user.getUserId());

        TaxProfileResponse response = new TaxProfileResponse(
                "Tax profile created successfully.",
                user.getUserId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                taxProfile.getProfileId(),
                state.getStateCode(),
                state.getStateName(),
                taxProfile.getTaxYear(),
                taxProfile.getFilingStatus().name(),
                taxProfile.getDependentCount()
        );
        return response;
    }

    private void validateFirstName(String firstName) {
        if (firstName == null || firstName.trim().isEmpty()) {
            throw new ValidationException("First name is required and cannot be empty.");
        }
    }

    private void validateLastName(String lastName) {
        if (lastName == null || lastName.trim().isEmpty()) {
            throw new ValidationException("Last name is required and cannot be empty.");
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email is required and cannot be empty.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ValidationException("Invalid email format: " + email);
        }
    }

    private void validateEmailUnique(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new ValidationException("Email already exists: " + email);
        }
    }

    private void validateStateName(String stateName) {
        if (stateName == null || stateName.trim().isEmpty()) {
            throw new ValidationException("State name is required and cannot be empty.");
        }
    }

    private void validateFilingStatus(String filingStatus) {
        try {
            FilingStatus.valueOf(filingStatus);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(
                    "Invalid filing status: " + filingStatus + ". Valid values are: SINGLE, MFJ, MFS, HOH.");
        }
    }

    private void validateTaxYear(int taxYear) {
        if (taxYear < MIN_TAX_YEAR || taxYear > MAX_TAX_YEAR) {
            throw new ValidationException(
                    "Tax year must be between " + MIN_TAX_YEAR + " and " + MAX_TAX_YEAR + ".");
        }
    }

    private void validateDependentCount(int dependentCount) {
        if (dependentCount < 0) {
            throw new ValidationException("Dependent count cannot be negative.");
        }
    }

    private State lookupState(String stateName) {
        return stateRepository.findByStateName(stateName)
                .orElseThrow(() -> new ValidationException(
                        "Invalid state: " + stateName + ". Please enter a valid state name like California, New York, Texas."));
    }

    private void validateNoDuplicateProfile(User user, int taxYear) {
        if (taxProfileRepository.existsByUserAndTaxYear(user, taxYear)) {
            throw new DuplicateProfileException(
                    "A tax profile already exists for this user for tax year " + taxYear + ".");
        }
    }
}
