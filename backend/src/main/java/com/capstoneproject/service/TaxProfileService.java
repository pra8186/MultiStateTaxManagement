package com.capstoneproject.service;

import com.capstoneproject.dto.CreateMyTaxProfileRequest;
import com.capstoneproject.dto.CreateTaxProfileRequest;
import com.capstoneproject.dto.TaxProfileResponse;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.exception.DuplicateProfileException;
import com.capstoneproject.exception.ValidationException;
import org.springframework.dao.DataIntegrityViolationException;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Year;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

@Service
public class TaxProfileService {

    private static final Logger LOGGER = Logger.getLogger(TaxProfileService.class.getName());

    private static final int MIN_TAX_YEAR = 2000;
    private static final String DEFAULT_FILING_STATUS = "SINGLE";
    private static final int DEFAULT_DEPENDENT_COUNT = 0;

    private final UserService userService;
    private final UserRepository userRepository;
    private final StateRepository stateRepository;
    private final TaxProfileRepositoryV1 taxProfileRepository;
    private final TaxProfileRepository taxProfileRepositoryNew;

    public TaxProfileService(UserService userService,
                             UserRepository userRepository,
                             StateRepository stateRepository,
                             TaxProfileRepositoryV1 taxProfileRepository,
                             TaxProfileRepository taxProfileRepositoryNew) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.stateRepository = stateRepository;
        this.taxProfileRepository = taxProfileRepository;
        this.taxProfileRepositoryNew = taxProfileRepositoryNew;
    }

    @Transactional
    public TaxProfileResponse createTaxProfile(CreateTaxProfileRequest request) {
        String firstName = request.getFirstName();
        String lastName = request.getLastName();
        String email = request.getEmail();
        String password = request.getPassword();
        String ssn = request.getSsn();
        String homeStateName = request.getHomeState();
        int taxYear = request.getTaxYear();
        String filingStatus = request.getFilingStatus();
        Integer dependentCount = request.getDependentCount();

        String resolvedFilingStatus = (filingStatus == null || filingStatus.trim().isEmpty())
                ? DEFAULT_FILING_STATUS : filingStatus.trim().toUpperCase();
        int resolvedDependentCount = (dependentCount == null) ? DEFAULT_DEPENDENT_COUNT : dependentCount;

        validateStateName(homeStateName);
        validateFilingStatus(resolvedFilingStatus);
        validateTaxYear(taxYear);
        validateDependentCount(resolvedDependentCount);

        User user = userService.findOrCreateUser(email, firstName, lastName, password, ssn);

        validateNoDuplicateProfile(user, taxYear);

        State state = lookupState(homeStateName);
        FilingStatus status = FilingStatus.valueOf(resolvedFilingStatus);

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
        int currentYear = Year.now().getValue();
        if (taxYear < MIN_TAX_YEAR || taxYear > currentYear) {
            throw new ValidationException(
                    "Tax year must be between " + MIN_TAX_YEAR + " and " + currentYear + ".");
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

    /**
     * Returns the user's tax profile for the given year. If one does not yet
     * exist, copies the user's most recent prior profile into a new row for
     * the requested year (carry-forward). Throws if the user has no prior
     * profile at all — that should not happen post-registration since signup
     * is required to create the first profile.
     */
    @Transactional
    public TaxProfile getOrCarryForward(User user, int taxYear) {
        return taxProfileRepository.findByUserAndTaxYear(user, taxYear)
                .orElseGet(() -> carryForward(user, taxYear));
    }

    private TaxProfile carryForward(User user, int taxYear) {
        TaxProfile prior = taxProfileRepository
                .findFirstByUserAndTaxYearLessThanOrderByTaxYearDesc(user, taxYear)
                .orElseThrow(() -> new ValidationException(
                        "No prior tax profile to carry forward for tax year " + taxYear + "."));

        TaxProfile next = new TaxProfile(user, prior.getHomeState(), taxYear, prior.getFilingStatus());
        next.setDependentCount(prior.getDependentCount());
        next.setEditable(false);  // Carry-forward profiles start locked; admin must open the edit window.

        try {
            return taxProfileRepository.save(next);
        } catch (DataIntegrityViolationException e) {
            // Race: another concurrent request created the same (user, year) row first.
            // The unique constraint protects us — fetch and return the winning row.
            return taxProfileRepository.findByUserAndTaxYear(user, taxYear)
                    .orElseThrow(() -> e);
        }
    }

    @Transactional(readOnly = true)
    public Optional<TaxProfile> findLatestForUser(UUID userId) {
        return taxProfileRepositoryNew.findFirstByUser_UserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public boolean userHasAnyProfile(UUID userId) {
        return findLatestForUser(userId).isPresent();
    }

    @Transactional
    public TaxProfile createForUser(UUID userId, CreateMyTaxProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ValidationException("User not found"));

        State homeState = stateRepository.findById(request.homeStateCode())
                .orElseThrow(() -> new ValidationException(
                        "Unknown home state code: " + request.homeStateCode()));

        FilingStatus filingStatus;
        try {
            filingStatus = FilingStatus.valueOf(request.filingStatus());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid filing status: " + request.filingStatus());
        }

        int currentTaxYear = Year.now().getValue();

        // Pre-check uniqueness to surface a clean 409 rather than letting the
        // (user_id, tax_year) constraint fire on transaction commit, where
        // it bubbles up outside the catch as DataIntegrityViolationException.
        if (taxProfileRepository.existsByUserAndTaxYear(user, currentTaxYear)) {
            throw new DuplicateProfileException(
                    "Tax profile for tax year " + currentTaxYear + " already exists for this user.");
        }

        TaxProfile profile = new TaxProfile(user, homeState, currentTaxYear, filingStatus);
        profile.setDependentCount(request.dependentCount());
        profile.setEditable(false);

        try {
            return taxProfileRepositoryNew.save(profile);
        } catch (DataIntegrityViolationException e) {
            // Race: another concurrent request inserted the same (user, year)
            // between the pre-check and save. Translate to a clean 409.
            throw new DuplicateProfileException(
                    "Tax profile for tax year " + currentTaxYear + " already exists for this user.");
        }
    }

    public TaxProfileResponse toResponse(TaxProfile profile, String message) {
        User user = profile.getUser();
        State homeState = profile.getHomeState();
        return new TaxProfileResponse(
                message,
                user.getUserId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                profile.getProfileId(),
                homeState.getStateCode(),
                homeState.getStateName(),
                profile.getTaxYear(),
                profile.getFilingStatus().name(),
                profile.getDependentCount() == null ? 0 : profile.getDependentCount()
        );
    }
}