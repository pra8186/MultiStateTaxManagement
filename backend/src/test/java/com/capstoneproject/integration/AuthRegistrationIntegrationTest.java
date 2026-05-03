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
import org.springframework.http.MediaType;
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
}