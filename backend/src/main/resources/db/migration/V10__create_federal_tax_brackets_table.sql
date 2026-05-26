CREATE TABLE federal_tax_brackets (
    bracket_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    filing_status VARCHAR NOT NULL,
    tax_year INTEGER NOT NULL,
    income_min DECIMAL NOT NULL,
    income_max DECIMAL NOT NULL,
    rate DECIMAL NOT NULL,
    CONSTRAINT chk_federal_tax_brackets_filing_status
        CHECK (filing_status IN ('SINGLE', 'MFJ', 'MFS', 'HOH'))
);

CREATE INDEX idx_federal_tax_brackets_year ON federal_tax_brackets (tax_year);
CREATE INDEX idx_federal_tax_brackets__year_status ON federal_tax_brackets (tax_year, filing_status);