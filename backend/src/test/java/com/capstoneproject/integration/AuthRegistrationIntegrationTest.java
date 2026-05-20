package com.capstoneproject.integration;

import com.capstoneproject.entity.User;
import com.capstoneproject.repository.TaxProfileRepositoryV1;
import com.capstoneproject.repository.UserRepository;
import com.capstoneproject.util.SsnEncryptionUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthRegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaxProfileRepositoryV1 taxProfileRepository;

    @Autowired
    private SsnEncryptionUtil ssnEncryptionUtil;

    // Stub the SMTP boundary so registration doesn't try to dial the test host.
    @MockBean
    private JavaMailSender mailSender;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        taxProfileRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void register_endToEnd_persistsUserWithHashedPasswordAndEncryptedSsn() throws Exception {
        String plainPassword = "Password123";
        String plainSsn = "123456789";

        Map<String, Object> body = new HashMap<>();
        body.put("email", "integration@example.com");
        body.put("password", plainPassword);
        body.put("firstName", "Integration");
        body.put("lastName", "Tester");
        body.put("ssn", plainSsn);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("integration@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));

        User saved = userRepository.findByEmail("integration@example.com").orElseThrow();
        assertNotNull(saved.getUserId());

        // Password is BCrypt-hashed, not plaintext.
        assertNotEquals(plainPassword, saved.getPasswordHash());
        assertTrue(passwordEncoder.matches(plainPassword, saved.getPasswordHash()));

        // SSN is encrypted, not raw 9 digits.
        assertNotEquals(plainSsn, saved.getSsnEncrypted());
        assertEquals(plainSsn, ssnEncryptionUtil.decrypt(saved.getSsnEncrypted()));
    }

    @Test
    void register_duplicateEmail_returns409EndToEnd() throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("email", "dup@example.com");
        body.put("password", "Password123");
        body.put("firstName", "Dup");
        body.put("lastName", "User");
        body.put("ssn", "987654321");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        // Second call with the same email — different SSN to avoid the unique-SSN constraint
        // tripping first; we want to verify the email duplicate check returns 409.
        body.put("ssn", "111222333");
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Duplicate Email"));
    }

    @Test
    void register_endToEnd_duplicateSsnReturns409() throws Exception {
        Map<String, Object> first = new HashMap<>();
        first.put("email", "ssn-a@example.com");
        first.put("password", "Password123");
        first.put("firstName", "First");
        first.put("lastName", "User");
        first.put("ssn", "555555555");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isCreated());

        // Same SSN, different email — must surface a 409 with Duplicate SSN.
        Map<String, Object> second = new HashMap<>();
        second.put("email", "ssn-b@example.com");
        second.put("password", "Password123");
        second.put("firstName", "Second");
        second.put("lastName", "User");
        second.put("ssn", "555555555");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(second)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Duplicate SSN"));
    }

    @Test
    void register_endToEnd_emailIsStoredLowercase() throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("email", "Alice@Example.COM");
        body.put("password", "Password123");
        body.put("firstName", "Alice");
        body.put("lastName", "Mixed");
        body.put("ssn", "222333444");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        User saved = userRepository.findByEmail("alice@example.com").orElseThrow();
        assertEquals("alice@example.com", saved.getEmail());
    }
}