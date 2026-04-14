ALTER TABLE state_tax_rules ALTER COLUMN dependent_exemption TYPE DECIMAL USING dependent_exemption::DECIMAL;
ALTER TABLE state_tax_rules ALTER COLUMN dependent_exemption SET DEFAULT 0;