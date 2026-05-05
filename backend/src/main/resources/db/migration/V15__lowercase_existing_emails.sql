-- Normalize all existing email values to lowercase so the application's
-- case-insensitive uniqueness contract is consistent across new and old data.
-- Application-level normalization (in UserService) ensures all future writes
-- are already lowercase.
UPDATE users
SET email = LOWER(email)
WHERE email <> LOWER(email);