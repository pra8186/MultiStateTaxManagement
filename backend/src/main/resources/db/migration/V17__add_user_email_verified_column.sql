ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Existing users predate the verification flow; treat them as already verified
-- so the new gate doesn't lock them out on next login.
UPDATE users SET email_verified = TRUE;