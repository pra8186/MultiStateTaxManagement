CREATE TABLE state_standard_deductions (
    deduction_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    state_code VARCHAR(2) NOT NULL,
    filing_status VARCHAR NOT NULL,
    tax_year INTEGER NOT NULL,
    amount DECIMAL NOT NULL,
    CONSTRAINT fk_state_standard_deductions_state
        FOREIGN KEY (state_code) REFERENCES states (state_code) ON DELETE RESTRICT,
    CONSTRAINT chk_state_standard_deductions_filing_status
        CHECK (filing_status IN ('SINGLE', 'MFJ', 'MFS', 'HOH'))
);

CREATE UNIQUE INDEX idx_state_std_ded_state_year_status ON state_standard_deductions (state_code, tax_year, filing_status);