package com.capstoneproject.service;

import com.capstoneproject.CapstoneProjectApplication;
import com.capstoneproject.dto.UserTaxOverviewResponse;
import com.capstoneproject.entity.BracketType;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.State;
import com.capstoneproject.entity.StateTaxBracket;
import com.capstoneproject.entity.StateTaxRule;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.User;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.entity.WorkType;
import com.capstoneproject.exception.DataNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.AutoConfigureTestEntityManager;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        classes = CapstoneProjectApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@Import(UserTaxOverviewDisplayServiceTest.SupportBeans.class)
@ActiveProfiles("test")
@Transactional
class UserTaxOverviewDisplayServiceTest {

    @TestConfiguration
    static class SupportBeans {
        @Bean
        @Primary
        Clock overviewTestClock() {
            return FIXED_CLOCK;
        }
    }

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2025-07-15T12:00:00Z"), ZoneOffset.UTC);

    private final EntityManager entityManager;
    private final UserTaxOverviewDisplayService service;

    private User user;
    private TaxProfile profile;

    private final PrintStream originalOut = System.out;
    private ByteArrayOutputStream capturedOut;

    @Autowired
    UserTaxOverviewDisplayServiceTest(EntityManager entityManager,
                                      UserTaxOverviewDisplayService service) {
        this.entityManager = entityManager;
        this.service = service;
    }

    @BeforeEach
    void setUp() {
        capturedOut = new ByteArrayOutputStream();
        System.setOut(new PrintStream(capturedOut, true, StandardCharsets.UTF_8));

        State va = new State("VA", "Virginia");
        State md = new State("MD", "Maryland");
        entityManager.persist(va);
        entityManager.persist(md);

        user = new User("overview@example.com", "hash", "Jane", "Smith", "ssn-overview-1");
        entityManager.persist(user);

        profile = new TaxProfile(user, va, 2025, FilingStatus.SINGLE);
        entityManager.persist(profile);

        WorkDayEntry vaEntry = new WorkDayEntry(profile, va,
                LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30),
                new BigDecimal("50000.00"), WorkType.ONSITE);
        WorkDayEntry mdEntry = new WorkDayEntry(profile, md,
                LocalDate.of(2025, 7, 1), LocalDate.of(2025, 12, 31),
                new BigDecimal("40000.00"), WorkType.REMOTE);
        entityManager.persist(vaEntry);
        entityManager.persist(mdEntry);

        StateTaxRule vaRule = new StateTaxRule(va, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        vaRule.setFilingThresholdDays(45);
        entityManager.persist(vaRule);

        StateTaxRule mdRule = new StateTaxRule(md, 2025, BracketType.MARGINAL, BigDecimal.ZERO);
        mdRule.setFilingThresholdDays(30);
        entityManager.persist(mdRule);

        entityManager.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("10000"), new BigDecimal("0.02")));
        entityManager.persist(new StateTaxBracket(va, FilingStatus.SINGLE, 2025,
                new BigDecimal("10000"), new BigDecimal("999999999"), new BigDecimal("0.05")));

        entityManager.persist(new StateTaxBracket(md, FilingStatus.SINGLE, 2025,
                new BigDecimal("0"), new BigDecimal("999999999"), new BigDecimal("0.032")));

        entityManager.flush();
        entityManager.clear();
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    @Test
    void test_displayUserTaxOverview_rejects_null_user_id() {
        assertThrows(IllegalArgumentException.class, () -> service.displayUserTaxOverview(null));
    }

    @Test
    void test_displayUserTaxOverviewFromInput_throws_illegal_argument_for_invalid_uuid() {
        assertThrows(IllegalArgumentException.class, () -> service.displayUserTaxOverviewFromInput("not-a-valid-uuid"));
    }

    @Test
    void test_displayUserTaxOverviewFromInput_throws_illegal_argument_for_blank() {
        assertThrows(IllegalArgumentException.class, () -> service.displayUserTaxOverviewFromInput("   "));
    }

    @Test
    void test_displayUserTaxOverview_returns_summary_and_state_rows_in_body() {
        ResponseEntity<UserTaxOverviewResponse> response = service.displayUserTaxOverview(user.getUserId());

        assertEquals(200, response.getStatusCode().value());
        UserTaxOverviewResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("Jane Smith", body.summary().fullName());
        assertEquals("VA — Virginia", body.summary().primaryState());
        assertEquals("SINGLE", body.summary().filingStatus());
        assertTrue(body.summary().workStates().contains("VA") && body.summary().workStates().contains("MD"));
        assertEquals(2025, body.summary().taxYear());
        assertEquals(2, body.summary().statesWorkedCount());
        assertTrue(body.perStateRatesAndThresholds().stream().anyMatch(r -> "45".equals(r.filingThresholdDays())));
        assertTrue(body.perStateRatesAndThresholds().stream().anyMatch(r -> "30".equals(r.filingThresholdDays())));
    }

    @Test
    void test_displayUserTaxOverviewFromInput_prints_summary_and_state_rows() {
        service.displayUserTaxOverviewFromInput(user.getUserId().toString());

        String out = capturedOut.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("Jane Smith"));
        assertTrue(out.contains("VA — Virginia"));
        assertTrue(out.contains("SINGLE"));
        assertTrue(out.contains("VA, MD") || out.contains("MD, VA"));
        assertTrue(out.contains("THRESHOLD_DAYS"));
        assertTrue(out.contains("45"));
        assertTrue(out.contains("30"));
        // H2 may persist DECIMAL rate with lower scale than BigDecimal("0.032"), so allow 0.03
        assertTrue(out.contains("0.032") || out.contains("0.03"), () -> "unexpected table output:\n" + out);
    }

    @Test
    void test_displayUserTaxOverview_no_work_entries_shows_empty_work_states() {
        // Reuse an existing state row from @BeforeEach (e.g. VA). Do not insert Texas (TX) here:
        // TX is also inserted by other tests that share the same H2 URL `jdbc:h2:mem:springtestdb`
        // and may commit, which causes duplicate PK on `states.state_code` for 'TX' at flush().
        State homeState = entityManager.find(State.class, "VA");
        User emptyUser = new User("emptywork@example.com", "hash", "Pat", "Lee", "ssn-empty-work-1");
        entityManager.persist(emptyUser);
        TaxProfile profileNoEntries = new TaxProfile(emptyUser, homeState, 2025, FilingStatus.SINGLE);
        entityManager.persist(profileNoEntries);
        entityManager.flush();
        entityManager.clear();

        ResponseEntity<UserTaxOverviewResponse> response = service.displayUserTaxOverview(emptyUser.getUserId());
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("(none for tax year)", response.getBody().summary().workStates());
        assertEquals(0, response.getBody().summary().statesWorkedCount());
        assertTrue(response.getBody().perStateRatesAndThresholds().isEmpty());

        service.displayUserTaxOverviewFromInput(emptyUser.getUserId().toString());
        String out = capturedOut.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("(none for tax year)"));
        assertTrue(out.contains("(no records)"));
    }

    @Test
    void test_displayUserTaxOverview_throws_when_profile_missing_for_tax_year() {
        User other = new User("other@example.com", "hash", "X", "Y", "ssn-overview-2");
        entityManager.persist(other);
        UUID otherId = other.getUserId();
        entityManager.flush();
        entityManager.clear();

        assertThrows(DataNotFoundException.class, () -> service.displayUserTaxOverview(otherId));
    }

    @Test
    void test_displayUserTaxOverview_excludes_home_state_when_no_work_entry_for_home() {
        User remoteUser = new User("remoteonly@example.com", "hash", "Alex", "Jones", "ssn-remote-only-1");
        entityManager.persist(remoteUser);

        State va = entityManager.find(State.class, "VA");
        State md = entityManager.find(State.class, "MD");
        TaxProfile remoteProfile = new TaxProfile(remoteUser, va, 2025, FilingStatus.SINGLE);
        entityManager.persist(remoteProfile);

        WorkDayEntry mdOnly = new WorkDayEntry(remoteProfile, md,
                LocalDate.of(2025, 3, 1), LocalDate.of(2025, 9, 30),
                new BigDecimal("60000.00"), WorkType.REMOTE);
        entityManager.persist(mdOnly);
        entityManager.flush();
        entityManager.clear();

        ResponseEntity<UserTaxOverviewResponse> response =
                service.displayUserTaxOverview(remoteUser.getUserId(), 2025);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("MD", response.getBody().summary().workStates());
        assertEquals(1, response.getBody().summary().statesWorkedCount());
        assertEquals("VA — Virginia", response.getBody().summary().primaryState());
    }

    @Test
    void test_displayUserTaxOverview_uses_requested_tax_year() {
        ResponseEntity<UserTaxOverviewResponse> response =
                service.displayUserTaxOverview(user.getUserId(), 2025);

        assertEquals(2025, response.getBody().summary().taxYear());
        assertEquals(2, response.getBody().summary().statesWorkedCount());
    }
}
