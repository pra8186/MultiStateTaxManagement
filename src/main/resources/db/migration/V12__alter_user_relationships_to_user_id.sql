-- Drop existing foreign keys
ALTER TABLE user_relationships DROP CONSTRAINT IF EXISTS fk_user_relationships_user_email;
ALTER TABLE user_relationships DROP CONSTRAINT IF EXISTS fk_user_relationships_partner_email;

-- Drop existing indexes
DROP INDEX IF EXISTS idx_user_relationships_user_email;
DROP INDEX IF EXISTS idx_user_relationships_partner_email;

-- Drop old columns
ALTER TABLE user_relationships DROP COLUMN IF EXISTS user_email;
ALTER TABLE user_relationships DROP COLUMN IF EXISTS partner_email;

-- Add new UUID columns
ALTER TABLE user_relationships ADD COLUMN user_id UUID NOT NULL;
ALTER TABLE user_relationships ADD COLUMN partner_id UUID;

-- Add foreign keys referencing users.user_id
ALTER TABLE user_relationships ADD CONSTRAINT fk_user_relationships_user_id
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE RESTRICT;
ALTER TABLE user_relationships ADD CONSTRAINT fk_user_relationships_partner_id
    FOREIGN KEY (partner_id) REFERENCES users(user_id) ON DELETE RESTRICT;

-- Create new indexes
CREATE INDEX idx_user_relationships_user_id ON user_relationships(user_id);
CREATE INDEX idx_user_relationships_partner_id ON user_relationships(partner_id);