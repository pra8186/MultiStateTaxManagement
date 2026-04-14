package com.capstoneproject.controller;

import com.capstoneproject.entity.State;
import com.capstoneproject.repository.StateRepository;
import com.capstoneproject.repository.TaxProfileRepository;
import com.capstoneproject.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaxProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TaxProfileRepository taxProfileRepository;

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
                "John", "Doe", "john@example.com", "California", 2024, "SINGLE", 2);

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
                "Jane", "Smith", "jane@example.com", "New York", 2024, null, null);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filingStatus").value("SINGLE"))
                .andExpect(jsonPath("$.dependentCount").value(0));
    }

    // ========== NEGATIVE TEST CASES ==========

    @Test
    void shouldReturn400ForEmptyFirstName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "", "Doe", "test@example.com", "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("First name is required and cannot be empty."));
    }

    @Test
    void shouldReturn400ForNullFirstName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                null, "Doe", "test@example.com", "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("First name is required and cannot be empty."));
    }

    @Test
    void shouldReturn400ForInvalidEmailFormat() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "invalidemail", "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid email format: invalidemail"));
    }

    @Test
    void shouldReturn400ForDuplicateEmail() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "First", "User", "duplicate@example.com", "California", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        Map<String, Object> duplicate = buildRequestMap(
                "Second", "User", "duplicate@example.com", "New York", 2025, "MFJ", 1);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Email already exists: duplicate@example.com"));
    }

    @Test
    void shouldReturn400ForInvalidStateName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "Narnia", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid state: Narnia. Please enter a valid state name like California, New York, Texas."));
    }

    @Test
    void shouldReturn400ForInvalidFilingStatus() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "California", 2024, "INVALID", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Invalid filing status: INVALID. Valid values are: SINGLE, MFJ, MFS, HOH."));
    }

    @Test
    void shouldReturn400ForEmptyStateName() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "", 2024, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("State name is required and cannot be empty."));
    }

    @Test
    void shouldReturn400ForTaxYearOutOfRange() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "California", 1999, "SINGLE", 0);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tax year must be between 2000 and 2030."));
    }

    @Test
    void shouldReturn400ForNegativeDependentCount() throws Exception {
        Map<String, Object> request = buildRequestMap(
                "John", "Doe", "test@example.com", "California", 2024, "SINGLE", -1);

        mockMvc.perform(post("/api/v1/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dependent count cannot be negative."));
    }

    // ========== HELPER METHODS ==========

    private Map<String, Object> buildRequestMap(String firstName, String lastName, String email,
                                                 String homeState, int taxYear,
                                                 String filingStatus, Integer dependentCount) {
        Map<String, Object> map = new HashMap<>();
        map.put("firstName", firstName);
        map.put("lastName", lastName);
        map.put("email", email);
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
