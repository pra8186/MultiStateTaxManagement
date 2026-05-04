package com.capstoneproject.controller;

import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.repository.WorkDayEntryRepositoryV1;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(WorkDayEntryControllerTest.SupportBeans.class)
class WorkDayEntryControllerTest {

    @TestConfiguration
    static class SupportBeans {
        @Bean
        @Primary
        Clock workDayEntryControllerTestClock() {
            // Pinned to 2024 so the existing 2024-based fixtures pass the new
            // past-year rejection rule.
            return Clock.fixed(Instant.parse("2024-01-01T00:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WorkDayEntryRepositoryV1 workDayEntryRepository;

    @Autowired
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StateRepository stateRepository;

    private UUID testUserId;
    private UUID testProfileId;

    @BeforeEach
    void setUp() {
        workDayEntryRepository.deleteAll();
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
        stateRepository.deleteAll();
        seedStates();
        createTestUserAndProfile();
    }

    // ========== CREATE — POSITIVE TEST CASES ==========

    @Test
    void shouldReturn201WhenWorkDayEntryCreatedSuccessfully() throws Exception {
        Map<String, Object> request = buildCreateMap(
                testProfileId.toString(), "California", "2024-01-15", "2024-06-30",
                75000.00, "REMOTE");

        mockMvc.perform(post("/api/v1/workdayentry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Work day entry registered successfully!"));
    }

    // ========== CREATE — NEGATIVE TEST CASES ==========

    @Test
    void shouldReturn400ForInvalidStateName() throws Exception {
        Map<String, Object> request = buildCreateMap(
                testProfileId.toString(), "Narnia", "2024-01-15", "2024-06-30",
                75000.00, "REMOTE");

        mockMvc.perform(post("/api/v1/workdayentry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value(
                        "Invalid state: Narnia. Please enter a valid state name like California, New York, Texas."))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldReturn400ForMissingProfileId() throws Exception {
        Map<String, Object> request = buildCreateMap(
                null, "California", "2024-01-15", "2024-06-30",
                75000.00, "REMOTE");

        mockMvc.perform(post("/api/v1/workdayentry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("Profile ID is required."));
    }

    @Test
    void shouldReturn400ForNegativeIncome() throws Exception {
        Map<String, Object> request = buildCreateMap(
                testProfileId.toString(), "California", "2024-01-15", "2024-06-30",
                -500.00, "REMOTE");

        mockMvc.perform(post("/api/v1/workdayentry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value("Income must be greater than or equal to 0."));
    }

    @Test
    void shouldReturn400ForInvalidWorkType() throws Exception {
        Map<String, Object> request = buildCreateMap(
                testProfileId.toString(), "California", "2024-01-15", "2024-06-30",
                75000.00, "INVALID");

        mockMvc.perform(post("/api/v1/workdayentry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message").value(
                        "Invalid work type: INVALID. Valid values are: REMOTE, ONSITE, CONFERENCE, RELOCATION."));
    }

    // ========== VALIDATE — GET with userId + startDate + endDate query params ==========

    @Test
    void shouldReturn200WhenValidateEndpointReceivesValidRequest() throws Exception {
        mockMvc.perform(get("/api/v1/workdayentry/validate")
                        .param("userId", testUserId.toString())
                        .param("startDate", "2024-01-15")
                        .param("endDate", "2024-06-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.message").value(
                        "Validation successful. Work day entry is ready to be created."));
    }

    @Test
    void shouldReturn400FromValidateEndpointForOverlappingDateRange() throws Exception {
        Map<String, Object> seed = buildCreateMap(
                testProfileId.toString(), "California", "2024-01-01", "2024-03-31",
                30000.00, "REMOTE");
        mockMvc.perform(post("/api/v1/workdayentry")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(seed)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/workdayentry/validate")
                        .param("userId", testUserId.toString())
                        .param("startDate", "2024-02-15")
                        .param("endDate", "2024-04-15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message",
                        org.hamcrest.Matchers.containsString("overlaps with an existing entry")));
    }

    @Test
    void shouldReturn400FromValidateEndpointForMissingUserId() throws Exception {
        // userId is a required @RequestParam — Spring throws MissingServletRequestParameterException,
        // which GlobalExceptionHandler maps to a 400 with the standard validation error shape.
        mockMvc.perform(get("/api/v1/workdayentry/validate")
                        .param("startDate", "2024-01-15")
                        .param("endDate", "2024-06-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message",
                        org.hamcrest.Matchers.containsString("userId")));
    }

    @Test
    void shouldReturn400FromValidateEndpointForEndDateBeforeStartDate() throws Exception {
        mockMvc.perform(get("/api/v1/workdayentry/validate")
                        .param("userId", testUserId.toString())
                        .param("startDate", "2024-06-30")
                        .param("endDate", "2024-01-15"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Validation Error"))
                .andExpect(jsonPath("$.message",
                        org.hamcrest.Matchers.containsString("End date must be on or after start date")));
    }

    @Test
    void validateEndpointShouldNotPersistEntry() throws Exception {
        mockMvc.perform(get("/api/v1/workdayentry/validate")
                        .param("userId", testUserId.toString())
                        .param("startDate", "2024-01-15")
                        .param("endDate", "2024-06-30"))
                .andExpect(status().isOk());

        long count = workDayEntryRepository.findByTaxProfile(
                taxProfileRepository.findById(testProfileId).orElseThrow()).size();
        org.junit.jupiter.api.Assertions.assertEquals(0, count);
    }

    // ========== HELPER METHODS ==========

    private Map<String, Object> buildCreateMap(String profileId, String homeState,
                                                String startDate, String endDate,
                                                Double income, String workType) {
        Map<String, Object> map = new HashMap<>();
        map.put("profileId", profileId);
        map.put("homeState", homeState);
        map.put("startDate", startDate);
        map.put("endDate", endDate);
        map.put("income", income);
        map.put("workType", workType);
        return map;
    }

    private void createTestUserAndProfile() {
        User user = new User("testuser@example.com", "hashedpassword123", "Test", "User", "encryptedssn123");
        user = userRepository.save(user);

        State california = stateRepository.findByStateName("California").orElseThrow();
        TaxProfile taxProfile = new TaxProfile(user, california, 2024, FilingStatus.SINGLE);
        taxProfile = taxProfileRepository.save(taxProfile);

        testUserId = user.getUserId();
        testProfileId = taxProfile.getProfileId();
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
