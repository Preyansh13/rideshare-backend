-- The Role enum already contains ADMIN, but V1 only allowed RIDER and DRIVER.
-- V1 must never be edited, so the constraint is replaced in a new migration.
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;

ALTER TABLE users
    ADD CONSTRAINT users_role_check
        CHECK (role IN ('RIDER', 'DRIVER', 'ADMIN'));