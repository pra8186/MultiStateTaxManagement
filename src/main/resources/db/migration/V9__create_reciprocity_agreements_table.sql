CREATE TABLE reciprocity_agreements (
    agreement_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    state1_code VARCHAR(2) NOT NULL,
    state2_code VARCHAR(2) NOT NULL,
    credit_type VARCHAR NOT NULL,
    CONSTRAINT fk_reciprocity_agreements_state1
        FOREIGN KEY (state1_code) REFERENCES states (state_code) ON DELETE RESTRICT,
    CONSTRAINT fk_reciprocity_agreements_state2
        FOREIGN KEY (state2_code) REFERENCES states (state_code) ON DELETE RESTRICT,
    CONSTRAINT chk_reciprocity_agreements_credit_type
        CHECK (credit_type IN ('FULL', 'PARTIAL'))
);

CREATE UNIQUE INDEX idx_reciprocity_state_pair ON reciprocity_agreements (state1_code, state2_code);