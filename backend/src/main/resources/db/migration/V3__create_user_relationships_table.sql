CREATE TABLE user_relationships (
    relationship_id UUID PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
    user_email VARCHAR NOT NULL,
    partner_email VARCHAR,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT fk_user_relationships_user_email
        FOREIGN KEY (user_email) REFERENCES users (email) ON DELETE RESTRICT,
    CONSTRAINT fk_user_relationships_partner_email
        FOREIGN KEY (partner_email) REFERENCES users (email) ON DELETE RESTRICT
);

CREATE INDEX idx_user_relationships_user_email ON user_relationships (user_email);
CREATE INDEX idx_user_relationships_partner_email ON user_relationships (partner_email);