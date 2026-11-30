-- Migrate the existing user model to the security model.
-- Preserve existing user IDs and password hashes.

CREATE TABLE app_role (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    CONSTRAINT uq_app_role_name UNIQUE(name)
);

CREATE TABLE app_permission (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    description VARCHAR(255),
    CONSTRAINT uq_app_permission_name UNIQUE(name)
);

CREATE TABLE app_user_role (
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES app_role(id),
    PRIMARY KEY(user_id, role_id)
);

CREATE INDEX idx_app_user_role_role ON app_user_role(role_id);

CREATE TABLE app_role_permission (
    role_id BIGINT NOT NULL REFERENCES app_role(id) ON DELETE CASCADE,
    permission_id BIGINT NOT NULL REFERENCES app_permission(id) ON DELETE CASCADE,
    PRIMARY KEY(role_id, permission_id)
);

CREATE INDEX idx_app_role_permission_permission
    ON app_role_permission(permission_id);

CREATE TABLE refresh_token (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    family_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT now(),
    revoked_at TIMESTAMP,
    CONSTRAINT uq_refresh_token_hash UNIQUE(token_hash)
);

CREATE INDEX idx_refresh_token_user ON refresh_token(user_id);
CREATE INDEX idx_refresh_token_family ON refresh_token(family_id);

-- Seed roles.
INSERT INTO app_role (name, description) VALUES
('ADMIN', 'System administrator'),
('REVIEWER', 'Reviews and verifies submitted content'),
('EDITOR', 'Creates and edits platform content'),
('CONTRIBUTOR', 'Contributes platform content');

-- Seed permissions.
INSERT INTO app_permission (name) VALUES
('VILLAGE_CREATE'),
('VILLAGE_UPDATE'),
('VILLAGE_DELETE'),
('POPULATION_CREATE'),
('POPULATION_UPDATE'),
('POPULATION_VERIFY'),
('POPULATION_DELETE'),
('SOURCE_CREATE'),
('SOURCE_UPDATE'),
('SOURCE_DELETE'),
('CONTENT_CREATE'),
('CONTENT_UPDATE'),
('CONTENT_VERIFY'),
('CONTENT_DELETE'),
('GEOCODING_USE'),
('AUDIT_READ'),
('USER_MANAGE');

-- ADMIN receives every permission.
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM app_role r
CROSS JOIN app_permission p
WHERE r.name = 'ADMIN';

-- CONTRIBUTOR permissions.
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM app_role r
JOIN app_permission p ON p.name IN (
    'POPULATION_CREATE',
    'POPULATION_UPDATE',
    'SOURCE_CREATE',
    'CONTENT_CREATE',
    'CONTENT_UPDATE'
)
WHERE r.name = 'CONTRIBUTOR';

-- EDITOR permissions.
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM app_role r
JOIN app_permission p ON p.name IN (
    'POPULATION_CREATE',
    'POPULATION_UPDATE',
    'SOURCE_CREATE',
    'SOURCE_UPDATE',
    'CONTENT_CREATE',
    'CONTENT_UPDATE',
    'VILLAGE_CREATE',
    'VILLAGE_UPDATE',
    'GEOCODING_USE'
)
WHERE r.name = 'EDITOR';

-- REVIEWER permissions.
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM app_role r
JOIN app_permission p ON p.name IN (
    'POPULATION_CREATE',
    'POPULATION_UPDATE',
    'SOURCE_CREATE',
    'CONTENT_CREATE',
    'CONTENT_UPDATE',
    'POPULATION_VERIFY',
    'CONTENT_VERIFY',
    'GEOCODING_USE',
    'AUDIT_READ'
)
WHERE r.name = 'REVIEWER';

-- Add the new user identity and account status fields.
ALTER TABLE app_user
    ADD COLUMN email VARCHAR(254),
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';

-- Preserve existing accounts using reserved, non-deliverable addresses.
UPDATE app_user
SET email = lower(trim(username)) || '@qaryati.invalid',
    status = CASE
        WHEN enabled THEN 'ACTIVE'
        ELSE 'DISABLED'
    END;

ALTER TABLE app_user
    ALTER COLUMN email SET NOT NULL;

ALTER TABLE app_user
    ADD CONSTRAINT uq_app_user_email UNIQUE(email);

ALTER TABLE app_user
    ADD CONSTRAINT ck_app_user_status
    CHECK (status IN ('ACTIVE', 'DISABLED', 'LOCKED'));

-- Preserve each existing user's role.
INSERT INTO app_user_role (user_id, role_id)
SELECT u.id, r.id
FROM app_user u
JOIN app_role r ON r.name = u.role;

-- Remove the old single-role user model.
ALTER TABLE app_user
    DROP CONSTRAINT ck_app_user_role;

ALTER TABLE app_user
    DROP COLUMN username,
    DROP COLUMN role,
    DROP COLUMN enabled;