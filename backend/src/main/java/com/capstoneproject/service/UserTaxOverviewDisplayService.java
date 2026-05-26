package com.capstoneproject.service;

import com.capstoneproject.dto.StateTaxRateThresholdRow;
import com.capstoneproject.dto.UserTaxOverviewResponse;
import com.capstoneproject.dto.UserTaxOverviewSummaryRow;
import com.capstoneproject.entity.FilingStatus;
import com.capstoneproject.entity.StateTaxBracket;
import com.capstoneproject.entity.StateTaxRule;
import com.capstoneproject.entity.TaxProfile;
import com.capstoneproject.entity.WorkDayEntry;
import com.capstoneproject.exception.DataNotFoundException;
import com.capstoneproject.repository.BaseRepository;
import com.capstoneproject.utility.Tableformatter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.ByteBuffer;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Loads overview data using native SQL via {@link BaseRepository} (raw {@code Object[]} rows),
 * then resolves entities in this service with {@link EntityManager#find}.
 */
@Service
public class UserTaxOverviewDisplayService {

    private static final Logger logger = LoggerFactory.getLogger(UserTaxOverviewDisplayService.class);

    /** Columns: profile_id, user_id, home_state_code, tax_year, dependent_count, filing_status, created_at */
    private static final String SQL_TAX_PROFILE_BY_USER_YEAR = """
            SELECT profile_id, user_id, home_state_code, tax_year, dependent_count, filing_status, created_at
            FROM tax_profiles
            WHERE user_id = ?1 AND tax_year = ?2
            LIMIT 1
            """;

    /** Columns: entry_id, profile_id, state_code, start_date, end_date, income, work_type, created_at */
    private static final String SQL_WORK_ENTRIES_BY_PROFILE = """
            SELECT entry_id, profile_id, state_code, start_date, end_date, income, work_type, created_at
            FROM work_day_entries
            WHERE profile_id = ?1
            ORDER BY start_date ASC, entry_id ASC
            """;

    private static final int COL_TAX_PROFILE_ID = 0;

    private static final int COL_WORK_ENTRY_ID = 0;

    private static final int COL_STATE_RULE_ID = 0;

    private static final int COL_STATE_BRACKET_ID = 0;

    private final BaseRepository<?> baseRepository;
    private final EntityManager entityManager;
    private final Clock clock;

    public UserTaxOverviewDisplayService(BaseRepository<?> baseRepository,
                                         ObjectProvider<Clock> clockProvider,
                                         EntityManager entityManager) {
        this.baseRepository = Objects.requireNonNull(baseRepository, "baseRepository must not be null");
        this.entityManager = Objects.requireNonNull(entityManager, "entityManager must not be null");
        Objects.requireNonNull(clockProvider, "clockProvider must not be null");
        this.clock = clockProvider.getIfAvailable(() -> Clock.systemDefaultZone());
    }

    /**
     * Parses {@code rawUserId} as a UUID, loads the overview, and prints tables to standard output.
     * Blank values throw {@link IllegalArgumentException}; malformed UUIDs throw {@link IllegalArgumentException}.
     */
    @Transactional(readOnly = true)
    public void displayUserTaxOverviewFromInput(String rawUserId) {
        if (rawUserId == null || rawUserId.isBlank()) {
            throw new IllegalArgumentException("User id is required");
        }
        String trimmed = rawUserId.trim();
        final UUID userId;
        try {
            userId = UUID.fromString(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid user id; expected a UUID: " + trimmed, ex);
        }
        UserTaxOverviewResponse overview = loadUserTaxOverview(userId, LocalDate.now(clock).getYear());
        printUserTaxOverview(overview);
    }

    /**
     * Resolves the tax year from the current date ({@link #clock}), loads the user's profile
     * for that year, loads work entries and state rules/brackets, and returns the overview as JSON-ready DTOs.
     *
     * @param userId user identifier
     * @return HTTP 200 with body on success; client errors propagate as {@link IllegalArgumentException}
     *         or {@link DataNotFoundException} for the REST layer to map to 4xx responses
     */
    @Transactional(readOnly = true)
    public ResponseEntity<UserTaxOverviewResponse> displayUserTaxOverview(UUID userId) {
        return displayUserTaxOverview(userId, null);
    }

    /**
     * Loads the overview for the given user and tax year. When {@code year} is null, uses the current calendar year.
     */
    @Transactional(readOnly = true)
    public ResponseEntity<UserTaxOverviewResponse> displayUserTaxOverview(UUID userId, Integer year) {
        int taxYear = year != null ? year : LocalDate.now(clock).getYear();
        return ResponseEntity.ok(loadUserTaxOverview(userId, taxYear));
    }

    private UserTaxOverviewResponse loadUserTaxOverview(UUID userId, int taxYear) {
        if (userId == null) {
            throw new IllegalArgumentException("userId must not be null");
        }
        logger.info("Building tax overview for user {} taxYear {}", userId, taxYear);

        try {
            TaxProfile profile = loadTaxProfile(userId, taxYear);
            List<WorkDayEntry> workEntries = loadWorkEntriesForProfile(profile.getProfileId());
            Set<String> workStateCodes = orderedDistinctStateCodes(workEntries);
            FilingStatus filingStatus = profile.getFilingStatus();

            Map<String, StateTaxRule> rulesByState = loadRulesByState(workStateCodes, taxYear);
            List<StateTaxBracket> brackets = loadBrackets(workStateCodes, taxYear, filingStatus);

            UserTaxOverviewSummaryRow summary = buildSummaryRow(profile, workStateCodes, taxYear);
            List<StateTaxRateThresholdRow> detailRows = buildStateTaxRateThresholdRows(
                    workStateCodes, rulesByState, brackets);
            return new UserTaxOverviewResponse(summary, detailRows);
        } catch (PersistenceException ex) {
            logger.error("Database error while loading tax overview for user {}", userId, ex);
            throw ex;
        }
    }

    private void printUserTaxOverview(UserTaxOverviewResponse overview) {
        printSummaryRow(overview.summary());
        Tableformatter.print(overview.perStateRatesAndThresholds(), detailColumns());
    }

    private void printSummaryRow(UserTaxOverviewSummaryRow row) {
        List<Tableformatter.Column<UserTaxOverviewSummaryRow>> cols = List.of(
                new Tableformatter.Column<>("NAME", 24, UserTaxOverviewSummaryRow::fullName),
                new Tableformatter.Column<>("PRIMARY_STATE", 28, UserTaxOverviewSummaryRow::primaryState),
                new Tableformatter.Column<>("FILING_STATUS", 16, UserTaxOverviewSummaryRow::filingStatus),
                new Tableformatter.Column<>("WORK_STATES", 36, UserTaxOverviewSummaryRow::workStates),
                new Tableformatter.Column<>("STATES_WORKED", 14, r -> Integer.toString(r.statesWorkedCount())),
                new Tableformatter.Column<>("TAX_YEAR", 10, r -> Integer.toString(r.taxYear())));
        Tableformatter.print(List.of(row), cols);
    }

    private TaxProfile loadTaxProfile(UUID userId, int taxYear) {
        Optional<Object[]> row = baseRepository.selectNativeSingle(
                SQL_TAX_PROFILE_BY_USER_YEAR,
                userId,
                taxYear);
        if (row.isEmpty()) {
            throw new DataNotFoundException(
                    "No tax profile for user " + userId + " and tax year " + taxYear);
        }
        UUID profileId = readUuid(row.get(), COL_TAX_PROFILE_ID);
        TaxProfile profile = entityManager.find(TaxProfile.class, profileId);
        if (profile == null) {
            throw new DataNotFoundException(
                    "No tax profile for user " + userId + " and tax year " + taxYear);
        }
        return profile;
    }

    private List<WorkDayEntry> loadWorkEntriesForProfile(UUID profileId) {
        if (profileId == null) {
            return List.of();
        }
        List<Object[]> rows = baseRepository.selectNativeList(SQL_WORK_ENTRIES_BY_PROFILE, profileId);
        List<WorkDayEntry> entries = new ArrayList<>(rows.size());
        for (Object[] r : rows) {
            if (r == null) {
                continue;
            }
            UUID entryId = readUuid(r, COL_WORK_ENTRY_ID);
            WorkDayEntry entry = entityManager.find(WorkDayEntry.class, entryId);
            if (entry != null) {
                entries.add(entry);
            }
        }
        return entries;
    }

    private Map<String, StateTaxRule> loadRulesByState(Set<String> stateCodes, int taxYear) {
        if (stateCodes == null || stateCodes.isEmpty()) {
            return Map.of();
        }
        List<String> codes = new ArrayList<>(stateCodes);
        StringBuilder inPlaceholders = new StringBuilder();
        for (int i = 0; i < codes.size(); i++) {
            if (i > 0) {
                inPlaceholders.append(',');
            }
            inPlaceholders.append('?').append(i + 2);
        }
        String sql = "SELECT rule_id, state_code, tax_year, bracket_type, filing_threshold_days, dependent_exemption "
                + "FROM state_tax_rules WHERE tax_year = ?1 AND state_code IN ("
                + inPlaceholders + ") ORDER BY state_code ASC";
        List<Object> params = new ArrayList<>();
        params.add(taxYear);
        params.addAll(codes);
        List<Object[]> rows = baseRepository.selectNativeList(sql, params.toArray());
        Map<String, StateTaxRule> map = new LinkedHashMap<>();
        for (Object[] r : rows) {
            if (r == null) {
                continue;
            }
            UUID ruleId = readUuid(r, COL_STATE_RULE_ID);
            StateTaxRule rule = entityManager.find(StateTaxRule.class, ruleId);
            if (rule != null) {
                map.putIfAbsent(rule.getState().getStateCode(), rule);
            }
        }
        return map;
    }

    private List<StateTaxBracket> loadBrackets(Set<String> stateCodes, int taxYear, FilingStatus filingStatus) {
        if (stateCodes == null || stateCodes.isEmpty() || filingStatus == null) {
            return List.of();
        }
        List<String> codes = new ArrayList<>(stateCodes);
        StringBuilder inPlaceholders = new StringBuilder();
        for (int i = 0; i < codes.size(); i++) {
            if (i > 0) {
                inPlaceholders.append(',');
            }
            inPlaceholders.append('?').append(i + 3);
        }
        String sql = "SELECT bracket_id, state_code, filing_status, tax_year, income_min, income_max, rate "
                + "FROM state_tax_brackets WHERE tax_year = ?1 AND filing_status = ?2 AND state_code IN ("
                + inPlaceholders + ") ORDER BY state_code ASC, income_min ASC";
        List<Object> params = new ArrayList<>();
        params.add(taxYear);
        params.add(filingStatus.name());
        params.addAll(codes);
        List<Object[]> rows = baseRepository.selectNativeList(sql, params.toArray());
        List<StateTaxBracket> brackets = new ArrayList<>(rows.size());
        for (Object[] r : rows) {
            if (r == null) {
                continue;
            }
            UUID bracketId = readUuid(r, COL_STATE_BRACKET_ID);
            StateTaxBracket bracket = entityManager.find(StateTaxBracket.class, bracketId);
            if (bracket != null) {
                brackets.add(bracket);
            }
        }
        return brackets;
    }

    private UserTaxOverviewSummaryRow buildSummaryRow(TaxProfile profile, Set<String> workStateCodes, int taxYear) {
        if (profile == null) {
            throw new IllegalArgumentException("profile must not be null");
        }
        if (profile.getUser() == null) {
            throw new IllegalStateException("Tax profile has no user loaded");
        }
        if (profile.getHomeState() == null) {
            throw new IllegalStateException("Tax profile has no home state loaded");
        }
        if (profile.getFilingStatus() == null) {
            throw new IllegalStateException("Tax profile has no filing status");
        }
        Set<String> states = workStateCodes != null ? workStateCodes : Set.of();
        String fullName = profile.getUser().getFirstName() + " " + profile.getUser().getLastName();
        String primary = profile.getHomeState().getStateCode() + " — " + profile.getHomeState().getStateName();
        String workStatesLabel = states.isEmpty()
                ? "(none for tax year)"
                : states.stream().collect(Collectors.joining(", "));
        return new UserTaxOverviewSummaryRow(
                fullName,
                primary,
                profile.getFilingStatus().name(),
                workStatesLabel,
                taxYear,
                states.size());
    }

    private List<StateTaxRateThresholdRow> buildStateTaxRateThresholdRows(
            Set<String> workStateCodes,
            Map<String, StateTaxRule> rulesByState,
            List<StateTaxBracket> brackets) {
        Set<String> codes = workStateCodes != null ? workStateCodes : Set.of();
        if (codes.isEmpty()) {
            return List.of();
        }
        Map<String, StateTaxRule> rules = rulesByState != null ? rulesByState : Map.of();
        List<StateTaxBracket> bracketList = brackets != null ? brackets : List.of();
        Map<String, List<StateTaxBracket>> bracketsByState = bracketList.stream()
                .filter(b -> b != null && b.getState() != null)
                .collect(Collectors.groupingBy(b -> b.getState().getStateCode(), LinkedHashMap::new, Collectors.toList()));
        List<StateTaxRateThresholdRow> rows = new ArrayList<>();
        for (String code : codes) {
            StateTaxRule rule = rules.get(code);
            String threshold = rule != null && rule.getFilingThresholdDays() != null
                    ? rule.getFilingThresholdDays().toString()
                    : "";
            String bracketType = rule != null && rule.getBracketType() != null
                    ? rule.getBracketType().name()
                    : "";
            List<StateTaxBracket> forState = bracketsByState.getOrDefault(code, List.of());
            if (forState.isEmpty()) {
                rows.add(new StateTaxRateThresholdRow(
                        code,
                        rule != null ? rule.getState().getStateName() : "",
                        threshold,
                        bracketType,
                        null,
                        null,
                        null));
                continue;
            }
            forState.sort(Comparator.comparing(StateTaxBracket::getIncomeMin));
            for (StateTaxBracket b : forState) {
                if (b == null || b.getState() == null) {
                    continue;
                }
                rows.add(new StateTaxRateThresholdRow(
                        b.getState().getStateCode(),
                        b.getState().getStateName(),
                        threshold,
                        bracketType,
                        b.getIncomeMin(),
                        b.getIncomeMax(),
                        b.getRate()));
            }
        }
        return rows;
    }

    private static List<Tableformatter.Column<StateTaxRateThresholdRow>> detailColumns() {
        return List.of(
                new Tableformatter.Column<>("STATE", 6, StateTaxRateThresholdRow::stateCode),
                new Tableformatter.Column<>("STATE_NAME", 18, StateTaxRateThresholdRow::stateName),
                new Tableformatter.Column<>("THRESHOLD_DAYS", 16, StateTaxRateThresholdRow::filingThresholdDays),
                new Tableformatter.Column<>("BRACKET_TYPE", 14, StateTaxRateThresholdRow::bracketType),
                new Tableformatter.Column<>("INCOME_MIN", 14, r -> r.incomeMin() == null ? "" : r.incomeMin().toPlainString()),
                new Tableformatter.Column<>("INCOME_MAX", 14, r -> r.incomeMax() == null ? "" : r.incomeMax().toPlainString()),
                new Tableformatter.Column<>("RATE", 12, r -> r.rate() == null ? "" : r.rate().toPlainString()));
    }

    private static Set<String> orderedDistinctStateCodes(List<WorkDayEntry> workEntries) {
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        if (workEntries == null) {
            return codes;
        }
        for (WorkDayEntry entry : workEntries) {
            if (entry == null || entry.getState() == null) {
                continue;
            }
            codes.add(entry.getState().getStateCode());
        }
        return codes;
    }

    private static UUID readUuid(Object[] row, int index) {
        if (row == null) {
            throw new IllegalArgumentException("result row must not be null");
        }
        if (index < 0 || index >= row.length) {
            throw new IllegalArgumentException("column index out of bounds: " + index);
        }
        Object value = row[index];
        if (value == null) {
            throw new IllegalArgumentException("UUID column " + index + " is null");
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof String s) {
            return UUID.fromString(s);
        }
        if (value instanceof byte[] bytes) {
            ByteBuffer bb = ByteBuffer.wrap(bytes);
            return new UUID(bb.getLong(), bb.getLong());
        }
        throw new IllegalArgumentException(
                "Cannot map column " + index + " to UUID; got " + (value == null ? "null" : value.getClass().getName()));
    }
}
