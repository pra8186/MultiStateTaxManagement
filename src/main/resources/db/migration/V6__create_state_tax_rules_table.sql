CREATE TABLE state_tax_rules (
    rule_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    state_code VARCHAR(2) NOT NULL,
    tax_year INTEGER NOT NULL,
    bracket_type VARCHAR NOT NULL,
    filing_threshold_days INTEGER,
    dependent_exemption REAL NOT NULL DEFAULT 0,
    CONSTRAINT fk_state_tax_rules_state
        FOREIGN KEY (state_code) REFERENCES states (state_code) ON DELETE RESTRICT,
    CONSTRAINT chk_state_tax_rules_bracket_type
        CHECK (bracket_type IN ('FLAT', 'MARGINAL', 'NONE'))
);

CREATE UNIQUE INDEX idx_state_tax_rules_state_year ON state_tax_rules (state_code, tax_year);