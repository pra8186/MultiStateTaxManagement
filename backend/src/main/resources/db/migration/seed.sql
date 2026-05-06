-- Dev seed aligned with TaxComputationService + WorkDayEntryService:
--   - tax_profiles.tax_year drives compute (API ?year is not applied in TaxComputationController).
--   - Every work state + home state needs state_tax_brackets for (tax_year, filing_status).
--     state_tax_rules may be omitted: TaxComputationService then uses a synthetic rule (threshold days 0,
--     no dependent exemption; bracket type inferred from bracket rows).
--   - FLAT states still need at least one state_tax_bracket row (first rate is used).
--   - Federal brackets required for (tax_year, filing_status).
--   - Work day entry dates must fall in the profile tax year (WorkDayEntryService validation).
--   - Use 2026 so dashboard default year (Calendar.getFullYear()) matches without changing the year dropdown.
--
-- Run after Flyway on an empty or reset dev DB. If a prior run failed: ROLLBACK; then re-run.
-- Optional: SET search_path TO capstone, public;

BEGIN;

SET search_path TO capstone, public;

/* ----- states (5); app StateSeedConfig may add MA, CT when states table was empty at boot ----- */
INSERT INTO states (state_code, state_name) VALUES
  ('CA', 'California'),
  ('NY', 'New York'),
  ('TX', 'Texas'),
  ('FL', 'Florida'),
  ('NJ', 'New Jersey')
ON CONFLICT (state_code) DO NOTHING;

/* ----- 2 users ----- */
INSERT INTO users (user_id, email, password_hash, first_name, last_name, ssn_encrypted)
VALUES
  ('00000000-0000-4000-8000-000000000001'::uuid,
   'alice.demo@example.com', 'hash_alice', 'Alice', 'Demo', 'enc_ssn_alice_001'),
  ('00000000-0000-4000-8000-000000000002'::uuid,
   'bob.demo@example.com',   'hash_bob',   'Bob',   'Demo', 'enc_ssn_bob_002');

/* ----- 2 user_relationships ----- */
INSERT INTO user_relationships (relationship_id, user_id, partner_id)
VALUES
  ('00000000-0000-4000-8000-000000000011'::uuid,
   '00000000-0000-4000-8000-000000000001'::uuid,
   '00000000-0000-4000-8000-000000000002'::uuid),
  ('00000000-0000-4000-8000-000000000012'::uuid,
   '00000000-0000-4000-8000-000000000002'::uuid,
   NULL);

/* ----- 2 tax_profiles (both tax_year 2026) ----- */
INSERT INTO tax_profiles (profile_id, user_id, home_state_code, tax_year, dependent_count, filing_status)
VALUES
  ('00000000-0000-4000-8000-000000000021'::uuid,
   '00000000-0000-4000-8000-000000000001'::uuid, 'CA', 2026, 0, 'SINGLE'),
  ('00000000-0000-4000-8000-000000000022'::uuid,
   '00000000-0000-4000-8000-000000000002'::uuid, 'NY', 2026, 1, 'MFJ');

/*
 * Profile 000...021: CA home SINGLE — work in CA + NY (reciprocity CA→NY used in service).
 * Profile 000...022: NY home MFJ — work only in NY (home = work state; compute still needs rules/brackets).
 */
INSERT INTO work_day_entries (entry_id, profile_id, state_code, start_date, end_date, income, work_type)
VALUES
  ('00000000-0000-4000-8000-000000000031'::uuid,
   '00000000-0000-4000-8000-000000000021'::uuid, 'CA',
   DATE '2026-01-15', DATE '2026-03-31', 50000.00, 'REMOTE'),
  ('00000000-0000-4000-8000-000000000032'::uuid,
   '00000000-0000-4000-8000-000000000021'::uuid, 'NY',
   DATE '2026-06-01', DATE '2026-08-31', 12000.50, 'ONSITE'),
  ('00000000-0000-4000-8000-000000000033'::uuid,
   '00000000-0000-4000-8000-000000000022'::uuid, 'NY',
   DATE '2026-02-01', DATE '2026-11-30', 80000.00, 'ONSITE');

/* ----- state_tax_rules (unique state_code + tax_year) ----- */
INSERT INTO state_tax_rules (rule_id, state_code, tax_year, bracket_type, filing_threshold_days, dependent_exemption)
VALUES
  ('00000000-0000-4000-8000-000000000041'::uuid, 'CA', 2026, 'MARGINAL', 45, 100.00),
  ('00000000-0000-4000-8000-000000000042'::uuid, 'NY', 2026, 'FLAT',    30, 200.00);

/* ----- state_tax_brackets (required for MARGINAL and FLAT; filing_status must match profile) ----- */
INSERT INTO state_tax_brackets (bracket_id, state_code, filing_status, tax_year, income_min, income_max, rate)
VALUES
  ('00000000-0000-4000-8000-000000000051'::uuid, 'CA', 'SINGLE', 2026, 0,       100000, 0.05),
  ('00000000-0000-4000-8000-000000000052'::uuid, 'CA', 'SINGLE', 2026, 100000, 500000, 0.09),
  ('00000000-0000-4000-8000-000000000053'::uuid, 'CA', 'MFJ',   2026, 0,       200000, 0.05),
  ('00000000-0000-4000-8000-000000000054'::uuid, 'CA', 'MFJ',   2026, 200000, 800000, 0.09),
  ('00000000-0000-4000-8000-000000000055'::uuid, 'NY', 'SINGLE', 2026, 0,      1000000, 0.045),
  ('00000000-0000-4000-8000-000000000056'::uuid, 'NY', 'MFJ',   2026, 0,      2000000, 0.042),
  ('00000000-0000-4000-8000-000000000057'::uuid, 'FL', 'SINGLE', 2026, 0,       500000, 0.04),
  ('00000000-0000-4000-8000-000000000058'::uuid, 'FL', 'SINGLE', 2026, 500000, 2000000, 0.05),
  ('00000000-0000-4000-8000-000000000059'::uuid, 'FL', 'MFJ',   2026, 0,      1000000, 0.04),
  ('00000000-0000-4000-8000-000000000060'::uuid, 'FL', 'MFJ',   2026, 1000000, 4000000, 0.05);

/* ----- state_standard_deductions (optional in code; provides realistic taxable income) ----- */
INSERT INTO state_standard_deductions (deduction_id, state_code, filing_status, tax_year, amount)
VALUES
  ('11111111-1111-4111-8111-111111111111'::uuid, 'CA', 'SINGLE', 2026, 5363.00),
  ('11111111-1111-4111-8111-111111111112'::uuid, 'CA', 'MFJ',   2026, 10726.00),
  ('11111111-1111-4111-8111-111111111113'::uuid, 'NY', 'SINGLE', 2026, 8000.00),
  ('11111111-1111-4111-8111-111111111114'::uuid, 'NY', 'MFJ',   2026, 16000.00),
  ('11111111-1111-4111-8111-111111111115'::uuid, 'FL', 'SINGLE', 2026, 5000.00),
  ('11111111-1111-4111-8111-111111111116'::uuid, 'FL', 'MFJ',   2026, 10000.00);

/* ----- reciprocity (home_state, work_state) — TaxComputationService looks up home CA + work NY ----- */
INSERT INTO reciprocity_agreements (agreement_id, state1_code, state2_code, credit_type)
VALUES
  ('22222222-2222-4222-8222-222222222201'::uuid, 'CA', 'NY', 'FULL'),
  ('22222222-2222-4222-8222-222222222202'::uuid, 'TX', 'FL', 'PARTIAL')
ON CONFLICT (state1_code, state2_code) DO NOTHING;

/* ----- federal_tax_brackets (year + filing_status) ----- */
INSERT INTO federal_tax_brackets (bracket_id, filing_status, tax_year, income_min, income_max, rate)
VALUES
  ('33333333-3333-4333-8333-333333333301'::uuid, 'SINGLE', 2026, 0,      100000, 0.22),
  ('33333333-3333-4333-8333-333333333302'::uuid, 'SINGLE', 2026, 100000, 200000, 0.24),
  ('33333333-3333-4333-8333-333333333311'::uuid, 'MFJ',    2026, 0,      200000, 0.20),
  ('33333333-3333-4333-8333-333333333312'::uuid, 'MFJ',    2026, 200000, 500000, 0.28);

COMMIT;
