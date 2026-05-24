-- Dev seed for capstoneproject. Idempotent: safe to re-run.
-- Aligns with TaxComputationService + WorkDayEntryService.
--
-- Coverage:
--   states                      : CA, NY, TX, FL, NJ, MA, CT
--   state_tax_rules             : one row per (state, 2026); ~70% mirrored to 2027
--   state_tax_brackets          : 2026 full set; 2027 ~70% of rows (deterministic ~30% removal)
--   state_standard_deductions   : 2026 full set; 2027 ~70% of rows
--   federal_tax_brackets        : 2026 full set; 2027 ~70% of rows
--   reciprocity_agreements      : a couple for testing
--   update_window               : default admin edit window (2026-12-20 .. 2026-12-31)
--   demo users / profiles / work_day_entries (Alice + Bob)
--
-- Bracket numbers are representative-but-fake — this is dev data, not policy.
-- The MFS rates mirror MFJ at half the income thresholds (real IRS pattern).
-- TX has no state income tax (bracket_type = NONE, no rows in state_tax_brackets / deductions).
--
-- Bracket income ranges start at 0; the top tier for each (state, status, year) or federal
-- (status, year) group extends to 999999999 — the upper bound used in application tests.


SET search_path TO capstone, public;

/* ---------- Reset 2026 / 2027 tax data so the seed is idempotent ---------- */
-- Order matters because of FKs; tax_profiles + work_day_entries reference
-- states but not the tax-data tables, so we can safely wipe just the rate tables.
DELETE FROM federal_tax_brackets        WHERE tax_year IN (2026, 2027);
DELETE FROM state_tax_brackets          WHERE tax_year IN (2026, 2027);
DELETE FROM state_standard_deductions   WHERE tax_year IN (2026, 2027);
DELETE FROM state_tax_rules             WHERE tax_year IN (2026, 2027);

/* ---------- States ---------- */
INSERT INTO states (state_code, state_name) VALUES
                                                ('CA', 'California'),
                                                ('NY', 'New York'),
                                                ('TX', 'Texas'),
                                                ('FL', 'Florida'),
                                                ('NJ', 'New Jersey'),
                                                ('MA', 'Massachusetts'),
                                                ('CT', 'Connecticut')
ON CONFLICT (state_code) DO NOTHING;

/* ---------- State tax rules (one row per state, 2026) ----------
   bracket_type:
     MARGINAL = progressive brackets (CA, NY, NJ, MA, CT)
     FLAT     = single rate applied to entire taxable income
     NONE     = no state income tax (TX, FL)
   filing_threshold_days = nonresident filing trigger
   dependent_exemption   = per-dependent dollar reduction off taxable income
*/
INSERT INTO state_tax_rules (state_code, tax_year, bracket_type, filing_threshold_days, dependent_exemption) VALUES
                                                                                                                 ('CA', 2026, 'MARGINAL', 45, 446.00),
                                                                                                                 ('NY', 2026, 'MARGINAL', 30, 1000.00),
                                                                                                                 ('NJ', 2026, 'MARGINAL', 30,  1500.00),
                                                                                                                 ('MA', 2026, 'FLAT',     30, 1000.00),
                                                                                                                 ('CT', 2026, 'MARGINAL', 30,    0.00),
                                                                                                                 ('TX', 2026, 'NONE',    NULL,    0.00),
                                                                                                                 ('FL', 2026, 'NONE',    NULL,    0.00);

/* ---------- State tax brackets (2026) ----------
   For taxed states only. MFS thresholds = MFJ thresholds / 2; HOH between SINGLE and MFJ.
   FLAT states (MA): a single bracket spanning [0, 999999999) with one rate.
   NONE states (TX, FL): no rows.
   Each group's top tier income_max = 999999999.
*/

-- California (MARGINAL): 4 brackets per status
INSERT INTO state_tax_brackets (state_code, filing_status, tax_year, income_min, income_max, rate) VALUES
                                                                                                       ('CA', 'SINGLE', 2026,       0,     50000, 0.0200),
                                                                                                       ('CA', 'SINGLE', 2026,   50000,    150000, 0.0600),
                                                                                                       ('CA', 'SINGLE', 2026,  150000,    500000, 0.0930),
                                                                                                       ('CA', 'SINGLE', 2026,  500000, 999999999, 0.1330),

                                                                                                       ('CA', 'MFJ',    2026,       0,    100000, 0.0200),
                                                                                                       ('CA', 'MFJ',    2026,  100000,    300000, 0.0600),
                                                                                                       ('CA', 'MFJ',    2026,  300000,   1000000, 0.0930),
                                                                                                       ('CA', 'MFJ',    2026, 1000000, 999999999, 0.1330),

                                                                                                       ('CA', 'MFS',    2026,       0,     50000, 0.0200),
                                                                                                       ('CA', 'MFS',    2026,   50000,    150000, 0.0600),
                                                                                                       ('CA', 'MFS',    2026,  150000,    500000, 0.0930),
                                                                                                       ('CA', 'MFS',    2026,  500000, 999999999, 0.1330),

                                                                                                       ('CA', 'HOH',    2026,       0,     70000, 0.0200),
                                                                                                       ('CA', 'HOH',    2026,   70000,    200000, 0.0600),
                                                                                                       ('CA', 'HOH',    2026,  200000,    700000, 0.0930),
                                                                                                       ('CA', 'HOH',    2026,  700000, 999999999, 0.1330);

-- New York (MARGINAL)
INSERT INTO state_tax_brackets (state_code, filing_status, tax_year, income_min, income_max, rate) VALUES
                                                                                                       ('NY', 'SINGLE', 2026,       0,     20000, 0.0400),
                                                                                                       ('NY', 'SINGLE', 2026,   20000,    100000, 0.0585),
                                                                                                       ('NY', 'SINGLE', 2026,  100000,    500000, 0.0685),
                                                                                                       ('NY', 'SINGLE', 2026,  500000, 999999999, 0.0882),

                                                                                                       ('NY', 'MFJ',    2026,       0,     40000, 0.0400),
                                                                                                       ('NY', 'MFJ',    2026,   40000,    200000, 0.0585),
                                                                                                       ('NY', 'MFJ',    2026,  200000,   1000000, 0.0685),
                                                                                                       ('NY', 'MFJ',    2026, 1000000, 999999999, 0.0882),

                                                                                                       ('NY', 'MFS',    2026,       0,     20000, 0.0400),
                                                                                                       ('NY', 'MFS',    2026,   20000,    100000, 0.0585),
                                                                                                       ('NY', 'MFS',    2026,  100000,    500000, 0.0685),
                                                                                                       ('NY', 'MFS',    2026,  500000, 999999999, 0.0882),

                                                                                                       ('NY', 'HOH',    2026,       0,     30000, 0.0400),
                                                                                                       ('NY', 'HOH',    2026,   30000,    150000, 0.0585),
                                                                                                       ('NY', 'HOH',    2026,  150000,    750000, 0.0685),
                                                                                                       ('NY', 'HOH',    2026,  750000, 999999999, 0.0882);

-- New Jersey (MARGINAL)
INSERT INTO state_tax_brackets (state_code, filing_status, tax_year, income_min, income_max, rate) VALUES
                                                                                                       ('NJ', 'SINGLE', 2026,       0,     35000, 0.0175),
                                                                                                       ('NJ', 'SINGLE', 2026,   35000,     75000, 0.0350),
                                                                                                       ('NJ', 'SINGLE', 2026,   75000,    500000, 0.0637),
                                                                                                       ('NJ', 'SINGLE', 2026,  500000, 999999999, 0.1075),

                                                                                                       ('NJ', 'MFJ',    2026,       0,     50000, 0.0175),
                                                                                                       ('NJ', 'MFJ',    2026,   50000,    100000, 0.0350),
                                                                                                       ('NJ', 'MFJ',    2026,  100000,    600000, 0.0637),
                                                                                                       ('NJ', 'MFJ',    2026,  600000, 999999999, 0.1075),

                                                                                                       ('NJ', 'MFS',    2026,       0,     25000, 0.0175),
                                                                                                       ('NJ', 'MFS',    2026,   25000,     50000, 0.0350),
                                                                                                       ('NJ', 'MFS',    2026,   50000,    300000, 0.0637),
                                                                                                       ('NJ', 'MFS',    2026,  300000, 999999999, 0.1075),

                                                                                                       ('NJ', 'HOH',    2026,       0,     40000, 0.0175),
                                                                                                       ('NJ', 'HOH',    2026,   40000,     85000, 0.0350),
                                                                                                       ('NJ', 'HOH',    2026,   85000,    550000, 0.0637),
                                                                                                       ('NJ', 'HOH',    2026,  550000, 999999999, 0.1075);

-- Connecticut (MARGINAL)
INSERT INTO state_tax_brackets (state_code, filing_status, tax_year, income_min, income_max, rate) VALUES
                                                                                                       ('CT', 'SINGLE', 2026,       0,     10000, 0.0200),
                                                                                                       ('CT', 'SINGLE', 2026,   10000,     50000, 0.0450),
                                                                                                       ('CT', 'SINGLE', 2026,   50000,    250000, 0.0550),
                                                                                                       ('CT', 'SINGLE', 2026,  250000, 999999999, 0.0699),

                                                                                                       ('CT', 'MFJ',    2026,       0,     20000, 0.0200),
                                                                                                       ('CT', 'MFJ',    2026,   20000,    100000, 0.0450),
                                                                                                       ('CT', 'MFJ',    2026,  100000,    500000, 0.0550),
                                                                                                       ('CT', 'MFJ',    2026,  500000, 999999999, 0.0699),

                                                                                                       ('CT', 'MFS',    2026,       0,     10000, 0.0200),
                                                                                                       ('CT', 'MFS',    2026,   10000,     50000, 0.0450),
                                                                                                       ('CT', 'MFS',    2026,   50000,    250000, 0.0550),
                                                                                                       ('CT', 'MFS',    2026,  250000, 999999999, 0.0699),

                                                                                                       ('CT', 'HOH',    2026,       0,     16000, 0.0200),
                                                                                                       ('CT', 'HOH',    2026,   16000,     80000, 0.0450),
                                                                                                       ('CT', 'HOH',    2026,   80000,    320000, 0.0550),
                                                                                                       ('CT', 'HOH',    2026,  320000, 999999999, 0.0699);

-- Massachusetts (FLAT — one bracket per status, single rate)
INSERT INTO state_tax_brackets (state_code, filing_status, tax_year, income_min, income_max, rate) VALUES
                                                                                                       ('MA', 'SINGLE', 2026, 0, 999999999, 0.0500),
                                                                                                       ('MA', 'MFJ',    2026, 0, 999999999, 0.0500),
                                                                                                       ('MA', 'MFS',    2026, 0, 999999999, 0.0500),
                                                                                                       ('MA', 'HOH',    2026, 0, 999999999, 0.0500);

/* ---------- State standard deductions ---------- */
INSERT INTO state_standard_deductions (state_code, filing_status, tax_year, amount) VALUES
                                                                                        ('CA', 'SINGLE', 2026,  5363.00),
                                                                                        ('CA', 'MFJ',    2026, 10726.00),
                                                                                        ('CA', 'MFS',    2026,  5363.00),
                                                                                        ('CA', 'HOH',    2026, 10726.00),

                                                                                        ('NY', 'SINGLE', 2026,  8000.00),
                                                                                        ('NY', 'MFJ',    2026, 16050.00),
                                                                                        ('NY', 'MFS',    2026,  8000.00),
                                                                                        ('NY', 'HOH',    2026, 11200.00),

                                                                                        ('NJ', 'SINGLE', 2026,  1000.00),
                                                                                        ('NJ', 'MFJ',    2026,  2000.00),
                                                                                        ('NJ', 'MFS',    2026,  1000.00),
                                                                                        ('NJ', 'HOH',    2026,  1500.00),

                                                                                        ('CT', 'SINGLE', 2026, 15000.00),
                                                                                        ('CT', 'MFJ',    2026, 24000.00),
                                                                                        ('CT', 'MFS',    2026, 12000.00),
                                                                                        ('CT', 'HOH',    2026, 19000.00),

                                                                                        ('MA', 'SINGLE', 2026,  4400.00),
                                                                                        ('MA', 'MFJ',    2026,  8800.00),
                                                                                        ('MA', 'MFS',    2026,  4400.00),
                                                                                        ('MA', 'HOH',    2026,  6800.00);

/* ---------- Federal tax brackets (2026) ----------
   Representative IRS-style 7-bracket structure for all four filing statuses.
   Top tier income_max = 999999999 for each filing status.
*/
INSERT INTO federal_tax_brackets (filing_status, tax_year, income_min, income_max, rate) VALUES
                                                                                             ('SINGLE', 2026,       0,     11600, 0.10),
                                                                                             ('SINGLE', 2026,   11600,     47150, 0.12),
                                                                                             ('SINGLE', 2026,   47150,    100525, 0.22),
                                                                                             ('SINGLE', 2026,  100525,    191950, 0.24),
                                                                                             ('SINGLE', 2026,  191950,    243725, 0.32),
                                                                                             ('SINGLE', 2026,  243725,    609350, 0.35),
                                                                                             ('SINGLE', 2026,  609350, 999999999, 0.37),

                                                                                             ('MFJ',    2026,       0,     23200, 0.10),
                                                                                             ('MFJ',    2026,   23200,     94300, 0.12),
                                                                                             ('MFJ',    2026,   94300,    201050, 0.22),
                                                                                             ('MFJ',    2026,  201050,    383900, 0.24),
                                                                                             ('MFJ',    2026,  383900,    487450, 0.32),
                                                                                             ('MFJ',    2026,  487450,    731200, 0.35),
                                                                                             ('MFJ',    2026,  731200, 999999999, 0.37),

                                                                                             ('MFS',    2026,       0,     11600, 0.10),
                                                                                             ('MFS',    2026,   11600,     47150, 0.12),
                                                                                             ('MFS',    2026,   47150,    100525, 0.22),
                                                                                             ('MFS',    2026,  100525,    191950, 0.24),
                                                                                             ('MFS',    2026,  191950,    243725, 0.32),
                                                                                             ('MFS',    2026,  243725,    365600, 0.35),
                                                                                             ('MFS',    2026,  365600, 999999999, 0.37),

                                                                                             ('HOH',    2026,       0,     16550, 0.10),
                                                                                             ('HOH',    2026,   16550,     63100, 0.12),
                                                                                             ('HOH',    2026,   63100,    100500, 0.22),
                                                                                             ('HOH',    2026,  100500,    191950, 0.24),
                                                                                             ('HOH',    2026,  191950,    243700, 0.32),
                                                                                             ('HOH',    2026,  243700,    609350, 0.35),
                                                                                             ('HOH',    2026,  609350, 999999999, 0.37);

/* ---------- 2027 tax data (mirror 2026, then drop ~30% deterministically) ---------- */
INSERT INTO state_tax_rules (state_code, tax_year, bracket_type, filing_threshold_days, dependent_exemption)
SELECT state_code, 2027, bracket_type, filing_threshold_days, dependent_exemption
FROM state_tax_rules
WHERE tax_year = 2026;

INSERT INTO state_tax_brackets (state_code, filing_status, tax_year, income_min, income_max, rate)
SELECT state_code, filing_status, 2027, income_min, income_max, rate
FROM state_tax_brackets
WHERE tax_year = 2026;

INSERT INTO state_standard_deductions (state_code, filing_status, tax_year, amount)
SELECT state_code, filing_status, 2027, amount
FROM state_standard_deductions
WHERE tax_year = 2026;

INSERT INTO federal_tax_brackets (filing_status, tax_year, income_min, income_max, rate)
SELECT filing_status, 2027, income_min, income_max, rate
FROM federal_tax_brackets
WHERE tax_year = 2026;

-- ~30% of 2027 state_tax_rules (2 of 7 states): FL and CT omitted for dev gap testing
DELETE FROM state_tax_rules
WHERE tax_year = 2027
  AND state_code IN ('FL', 'CT');

-- ~30% of 2027 state_standard_deductions (6 of 20 rows)
DELETE FROM state_standard_deductions
WHERE tax_year = 2027
  AND (state_code, filing_status) IN (
      ('CA', 'MFS'),
      ('NY', 'HOH'),
      ('NJ', 'MFJ'),
      ('CT', 'SINGLE'),
      ('MA', 'MFS'),
      ('NY', 'MFS')
  );

-- ~30% of 2027 state_tax_brackets (20 of 68 rows; md5 ordering for reproducible pseudo-random pick)
DELETE FROM state_tax_brackets
WHERE tax_year = 2027
  AND bracket_id IN (
      SELECT bracket_id
      FROM state_tax_brackets
      WHERE tax_year = 2027
      ORDER BY md5(state_code || filing_status || income_min::text || income_max::text)
      LIMIT (SELECT COUNT(*) * 30 / 100 FROM state_tax_brackets WHERE tax_year = 2027)
  );

-- ~30% of 2027 federal_tax_brackets (8 of 28 rows)
DELETE FROM federal_tax_brackets
WHERE tax_year = 2027
  AND bracket_id IN (
      SELECT bracket_id
      FROM federal_tax_brackets
      WHERE tax_year = 2027
      ORDER BY md5(filing_status || income_min::text || income_max::text)
      LIMIT (SELECT COUNT(*) * 30 / 100 FROM federal_tax_brackets WHERE tax_year = 2027)
  );

-- After partial 2027 removal, extend each surviving bracket group's top tier to max supported income
UPDATE state_tax_brackets stb
SET income_max = 999999999
FROM (
    SELECT state_code, filing_status, tax_year, MAX(income_max) AS top_max
    FROM state_tax_brackets
    WHERE tax_year = 2027
    GROUP BY state_code, filing_status, tax_year
) tops
WHERE stb.state_code = tops.state_code
  AND stb.filing_status = tops.filing_status
  AND stb.tax_year = tops.tax_year
  AND stb.income_max = tops.top_max;

UPDATE federal_tax_brackets ftb
SET income_max = 999999999
FROM (
    SELECT filing_status, tax_year, MAX(income_max) AS top_max
    FROM federal_tax_brackets
    WHERE tax_year = 2027
    GROUP BY filing_status, tax_year
) tops
WHERE ftb.filing_status = tops.filing_status
  AND ftb.tax_year = tops.tax_year
  AND ftb.income_max = tops.top_max;

/* ---------- Reciprocity agreements ---------- */
INSERT INTO reciprocity_agreements (state1_code, state2_code, credit_type) VALUES
                                                                               ('NJ', 'NY', 'FULL'),
                                                                               ('CT', 'NY', 'PARTIAL')
ON CONFLICT (state1_code, state2_code) DO NOTHING;

/* ---------- Demo users (Alice + Bob) ----------
   user_id and SSN are dev-only. Real registration goes through /api/v1/auth/register.
*/
INSERT INTO users (user_id, email, password_hash, first_name, last_name, ssn_encrypted)
VALUES
    ('00000000-0000-4000-8000-000000000001'::uuid,
     'alice.demo@example.com', '$2a$10$DLKYvso3nC18dd0B.osAkuF11v7wEU7dKCKqGIvSHnQaqyH5iscPG', 'Alice', 'Demo', 'enc_ssn_alice_001'),
    ('00000000-0000-4000-8000-000000000002'::uuid,
     'bob.demo@example.com',   'hash_bob',   'Bob',   'Demo', 'enc_ssn_bob_002'),
     ('00000000-0000-4000-8000-000000000099'::uuid,
     'admin@intuit.com','$2a$10$DLKYvso3nC18dd0B.osAkuF11v7wEU7dKCKqGIvSHnQaqyH5iscPG','Admin','User','enc_ssn_admin_001')
ON CONFLICT (user_id) DO NOTHING;

-- the hash $2a$10$DLKYvso3nC18dd0B.osAkuF11v7wEU7dKCKqGIvSHnQaqyH5iscPG' ==> represents the passwoord sharmaPrakhar


INSERT INTO user_relationships (relationship_id, user_id, partner_id) VALUES
                                                                          ('00000000-0000-4000-8000-000000000011'::uuid,
                                                                           '00000000-0000-4000-8000-000000000001'::uuid,
                                                                           '00000000-0000-4000-8000-000000000002'::uuid),
                                                                          ('00000000-0000-4000-8000-000000000012'::uuid,
                                                                           '00000000-0000-4000-8000-000000000002'::uuid,
                                                                           NULL)
ON CONFLICT (relationship_id) DO NOTHING;
INSERT INTO tax_profiles (profile_id, user_id, home_state_code, tax_year, dependent_count, filing_status) VALUES
                                                                                                              ('00000000-0000-4000-8000-000000000021'::uuid,
                                                                                                               '00000000-0000-4000-8000-000000000001'::uuid, 'CA', 2025, 0, 'SINGLE'),
                                                                                                              ('00000000-0000-4000-8000-000000000022'::uuid,
                                                                                                               '00000000-0000-4000-8000-000000000002'::uuid, 'NY', 2026, 1, 'MFJ')
ON CONFLICT (profile_id) DO NOTHING;
INSERT INTO work_day_entries (entry_id, profile_id, state_code, start_date, end_date, income, work_type) VALUES
                                                                                                             ('00000000-0000-4000-8000-000000000031'::uuid,
                                                                                                              '00000000-0000-4000-8000-000000000021'::uuid, 'CA',
                                                                                                              DATE '2025-01-15', DATE '2025-03-31', 50000.00, 'REMOTE'),
                                                                                                             ('00000000-0000-4000-8000-000000000032'::uuid,
                                                                                                              '00000000-0000-4000-8000-000000000021'::uuid, 'NY',
                                                                                                              DATE '2025-06-01', DATE '2025-08-31', 12000.50, 'ONSITE'),
                                                                                                             ('00000000-0000-4000-8000-000000000033'::uuid,
                                                                                                              '00000000-0000-4000-8000-000000000022'::uuid, 'NY',
                                                                                                              DATE '2026-02-01', DATE '2026-11-30', 80000.00, 'ONSITE')
ON CONFLICT (entry_id) DO NOTHING;

INSERT INTO update_window (update_window_id, start_date, end_date) VALUES
    ('00000000-0000-4000-8000-000000000090'::uuid, DATE '2026-12-20', DATE '2026-12-31')
ON CONFLICT (update_window_id) DO NOTHING;

-- update users set email_verified='t' where user_id='00000000-0000-4000-8000-000000000099';