CREATE TABLE state_tax_brackets (
    bracket_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    state_code VARCHAR(2) NOT NULL,
    filing_status VARCHAR NOT NULL,
    tax_year INTEGER NOT NULL,
    income_min DECIMAL NOT NULL,
    income_max DECIMAL NOT NULL,
    rate DECIMAL NOT NULL,
    CONSTRAINT fk_state_tax_brackets_state
        FOREIGN KEY (state_code) REFERENCES states (state_code) ON DELETE RESTRICT,
    CONSTRAINT chk_state_tax_brackets_filing_status
        CHECK (filing_status IN ('SINGLE', 'MFJ', 'MFS', 'HOH'))
);

CREATE INDEX idx_state_tax_brackets_state_year ON state_tax_brackets (state_code, tax_year);
CREATE INDEX idx_state_tax_brackets_state_year_status ON state_tax_brackets (state_code, tax_year, filing_status);