ALTER TABLE users
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Existing users predate the verification flow; treat them as already verified
-- so the new gate doesn't lock them out on next login.
update users set email_verified='t' where user_id in 
('00000000-0000-4000-8000-000000000099','00000000-0000-4000-8000-000000000001') ;