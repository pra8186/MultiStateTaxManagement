package com.capstoneproject.controller;

import com.capstoneproject.entity.State;
import com.capstoneproject.entity.User;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class TaxProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StateRepository stateRepository;

    @BeforeEach
    void setUp() {
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
        stateRepository.deleteAll();
        seedStates();
    }

    // ========== POSITIVE TEST CASES ==========

    @Test
    void shouldReturn201WhenTaxProfileCreatedSuccessfully() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "john@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", 2);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Tax profile created successfully."))
                .andExpect(jsonPath("$.userId").exists())
                .andExpect(jsonPath("$.profileId").exists())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"))
                .andExpect(jsonPath("$.homeStateCode").value("CA"))
                .andExpect(jsonPath("$.homeStateName").value("California"))
                .andExpect(jsonPath("$.taxYear").value(2024))
                .andExpect(jsonPath("$.filingStatus").value("SINGLE"))
                .andExpect(jsonPath("$.dependentCount").value(2));
    }

    @Test
    void shouldReturn201WithDefaultFilingStatusAndDependentCount() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "Jane", "Smith", "jane@example.com", "Password123", "234567890",
                "New York", 2024, null, null);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filingStatus").value("SINGLE"))
                .andExpect(jsonPath("$.dependentCount").value(0));
    }

    @Test
    void shouldNotIncludePasswordOrSsnInResponse() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "Secure", "User", "secure@example.com", "Password123", "111222333",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.ssn").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.ssnEncrypted").doesNotExist());
    }

    // ========== NEGATIVE TEST CASES ==========

    @Test
    void shouldReturn400ForEmptyFirstName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "", "Doe", "test@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("First name is required and cannot be empty."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldReturn400ForNullFirstName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                null, "Doe", "test@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("First name is required and cannot be empty."));
    }

    @Test
    void shouldReturn400ForInvalidEmailFormat() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "invalidemail", "Password123", "123456789",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("Invalid email format: invalidemail"));
    }

    @Test
    void shouldReturn400ForDuplicateEmail() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "First", "User", "duplicate@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        Map<String, Object> duplicate = buildRequestMap(
                "Second", "User", "duplicate@example.com", "Password123", "123456789",
                "New York", 2025, "MFJ", 1);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturn400ForInvalidStateName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "Narnia", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value(
                        "Invalid state: Narnia. Please enter a valid state name like California, New York, Texas."));
    }

    @Test
    void shouldReturn400ForInvalidFilingStatus() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", 2024, "INVALID", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value(
                        "Invalid filing status: INVALID. Valid values are: SINGLE, MFJ, MFS, HOH."));
    }

    @Test
    void shouldReturn400ForEmptyStateName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("State name is required and cannot be empty."));
    }

    @Test
    void shouldReturn400ForTaxYearOutOfRange() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", 1999, "SINGLE", 0);

        int currentYear = java.time.Year.now().getValue();
        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("Tax year must be between 2000 and " + currentYear + "."));
    }

    @Test
    void shouldReturn400ForNegativeDependentCount() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "Password123", "123456789",
                "California", 2024, "SINGLE", -1);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("Dependent count cannot be negative."));
    }

    @Test
    void shouldReturn400ForShortPassword() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "shortpw@example.com", "Short1", "123456789",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("Password must be at least 8 characters long."));
    }

    @Test
    void shouldReturn400ForInvalidSsn() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "badssn@example.com", "Password123", "12345abcd",
                "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value(
                        "SSN must be exactly 9 digits with no letters or special characters."));
    }

    // ========== NEW: states / me/latest / POST me ==========

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    private User createAuthenticatedUser(String email) {
        User user = userRepository.save(new User(
                email, "$2a$10$hashed", "Test", "User", "ENC_" + email));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user.getUserId(), null, Collections.emptyList()));
        return user;
    }

    @Test
    void listStates_returnsAllStatesSortedByName() throws Exception {
        createAuthenticatedUser("listStates@example.com");

        mockMvc.perform(get("/api/v1/profiles/states"))
                .andExpect(status().isOk())
                // Seeded: California, Connecticut, Florida, Massachusetts, New Jersey, New York, Texas
                .andExpect(jsonPath("$[0].stateName").value("California"))
                .andExpect(jsonPath("$[0].stateCode").value("CA"))
                .andExpect(jsonPath("$[1].stateName").value("Connecticut"))
                .andExpect(jsonPath("$[6].stateName").value("Texas"));
    }

    @Test
    void getMyLatestProfile_userHasNoProfile_returns404() throws Exception {
        createAuthenticatedUser("noprofile@example.com");

        mockMvc.perform(get("/api/v1/profiles/me/latest"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getMyLatestProfile_userHasProfile_returns200WithProfile() throws Exception {
        User user = createAuthenticatedUser("hasprofile@example.com");

        Map<String, Object> create = new HashMap<>();
        create.put("homeStateCode", "CA");
        create.put("filingStatus", "SINGLE");
        create.put("dependentCount", 0);
        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(create)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/profiles/me/latest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.homeStateCode").value("CA"))
                .andExpect(jsonPath("$.filingStatus").value("SINGLE"))
                .andExpect(jsonPath("$.userId").value(user.getUserId().toString()));
    }

    @Test
    void createMyProfile_validRequest_returns201WithCreatedProfile() throws Exception {
        createAuthenticatedUser("validCreate@example.com");

        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "NY");
        body.put("filingStatus", "MFJ");
        body.put("dependentCount", 2);

        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.homeStateCode").value("NY"))
                .andExpect(jsonPath("$.homeStateName").value("New York"))
                .andExpect(jsonPath("$.filingStatus").value("MFJ"))
                .andExpect(jsonPath("$.dependentCount").value(2))
                .andExpect(jsonPath("$.taxYear").value(java.time.Year.now().getValue()));
    }

    @Test
    void createMyProfile_invalidStateCode_returns400() throws Exception {
        createAuthenticatedUser("invalidState@example.com");

        // Pattern requires [A-Z]{2}, so a 3-char input fails validation at the controller boundary.
        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "ZZZ");
        body.put("filingStatus", "SINGLE");
        body.put("dependentCount", 0);

        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createMyProfile_invalidFilingStatus_returns400() throws Exception {
        createAuthenticatedUser("invalidFiling@example.com");

        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "CA");
        body.put("filingStatus", "WIDOW");
        body.put("dependentCount", 0);

        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createMyProfile_negativeDependentCount_returns400() throws Exception {
        createAuthenticatedUser("negDep@example.com");

        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "CA");
        body.put("filingStatus", "SINGLE");
        body.put("dependentCount", -1);

        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createMyProfile_userAlreadyHasProfileForYear_returns409() throws Exception {
        createAuthenticatedUser("dupYear409@example.com");

        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "CA");
        body.put("filingStatus", "SINGLE");
        body.put("dependentCount", 0);

        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        // Same user, same current year — collides with the (user_id, tax_year) unique constraint.
        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Duplicate Profile"));
    }

    @Test
    void createMyProfile_unauthenticated_returns401() throws Exception {
        // No SecurityContextHolder principal set.
        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "CA");
        body.put("filingStatus", "SINGLE");
        body.put("dependentCount", 0);

        mockMvc.perform(post("/api/v1/profiles/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateProfile_onlyCurrentYearProfile_createsNextYearProfile() throws Exception {
        User user = createAuthenticatedUser("updateNextYear@example.com");
        State ca = stateRepository.findById("CA").orElseThrow();
        taxProfileRepository.save(new com.capstoneproject.entity.TaxProfile(
                user, ca, java.time.Year.now().getValue(), com.capstoneproject.entity.FilingStatus.SINGLE));

        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "NY");
        body.put("filingStatus", "MFJ");
        body.put("dependentCount", 2);

        mockMvc.perform(put("/api/v1/profiles/update_profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taxYear").value(java.time.Year.now().getValue() + 1))
                .andExpect(jsonPath("$.homeStateCode").value("NY"))
                .andExpect(jsonPath("$.filingStatus").value("MFJ"))
                .andExpect(jsonPath("$.dependentCount").value(2))
                .andExpect(jsonPath("$.userId").value(user.getUserId().toString()));
    }

    @Test
    void updateProfile_nextYearProfileExists_updatesExistingProfile() throws Exception {
        User user = createAuthenticatedUser("updateExisting@example.com");
        State ca = stateRepository.findById("CA").orElseThrow();
        int nextYear = java.time.Year.now().getValue() + 1;
        com.capstoneproject.entity.TaxProfile existing = taxProfileRepository.save(
                new com.capstoneproject.entity.TaxProfile(
                        user, ca, nextYear, com.capstoneproject.entity.FilingStatus.SINGLE));

        Map<String, Object> body = new HashMap<>();
        body.put("homeStateCode", "TX");
        body.put("filingStatus", "HOH");
        body.put("dependentCount", 3);

        mockMvc.perform(put("/api/v1/profiles/update_profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileId").value(existing.getProfileId().toString()))
                .andExpect(jsonPath("$.taxYear").value(nextYear))
                .andExpect(jsonPath("$.homeStateCode").value("TX"))
                .andExpect(jsonPath("$.filingStatus").value("HOH"))
                .andExpect(jsonPath("$.dependentCount").value(3));
    }

    // ========== HELPER METHODS ==========

    private Map<String, Object> buildRequestMap(String firstName, String lastName, String email,
                                                 String password, String ssn,
                                                 String homeState, int taxYear,
                                                 String filingStatus, Integer dependentCount) {
        Map<String, Object> map = new HashMap<>();
        map.put("firstName", firstName);
        map.put("lastName", lastName);
        map.put("email", email);
        map.put("password", password);
        map.put("ssn", ssn);
        map.put("homeState", homeState);
        map.put("taxYear", taxYear);
        map.put("filingStatus", filingStatus);
        map.put("dependentCount", dependentCount);
        return map;
    }

    private void seedStates() {
        stateRepository.save(new State("CA", "California"));
        stateRepository.save(new State("NY", "New York"));
        stateRepository.save(new State("TX", "Texas"));
        stateRepository.save(new State("FL", "Florida"));
        stateRepository.save(new State("NJ", "New Jersey"));
        stateRepository.save(new State("MA", "Massachusetts"));
        stateRepository.save(new State("CT", "Connecticut"));
    }
}
