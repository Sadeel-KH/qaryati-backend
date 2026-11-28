
INSERT INTO app_role (name, description) VALUES
    ('ADMIN',       'Full access, manages users and roles'),
    ('REVIEWER',    'Verifies or rejects submitted data and reads the audit log'),
    ('EDITOR',      'Manages villages, sources and content'),
    ('CONTRIBUTOR', 'Submits and edits draft data');

INSERT INTO app_permission (name, description) VALUES
    ('VILLAGE_CREATE',    'Create villages'),
    ('VILLAGE_UPDATE',    'Update villages, their names and relations'),
    ('VILLAGE_DELETE',    'Delete villages'),
    ('POPULATION_CREATE', 'Create draft population records'),
    ('POPULATION_UPDATE', 'Edit draft population records and their sources'),
    ('POPULATION_VERIFY', 'Verify or reject population records'),
    ('POPULATION_DELETE', 'Delete population records'),
    ('SOURCE_CREATE',     'Create sources'),
    ('SOURCE_UPDATE',     'Update sources'),
    ('SOURCE_DELETE',     'Delete sources'),
    ('CONTENT_CREATE',    'Create history, heritage, economy and facility entries'),
    ('CONTENT_UPDATE',    'Update history, heritage, economy and facility entries'),
    ('CONTENT_VERIFY',    'Verify content entries'),
    ('CONTENT_DELETE',    'Delete content entries'),
    ('GEOCODING_USE',     'Use the geocoding helper'),
    ('AUDIT_READ',        'Read the audit log'),
    ('USER_MANAGE',       'Manage users, roles and account status');

-- ADMIN: every permission
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM app_role r CROSS JOIN app_permission p WHERE r.name = 'ADMIN';

-- CONTRIBUTOR
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM app_role r JOIN app_permission p
    ON p.name IN ('POPULATION_CREATE', 'POPULATION_UPDATE', 'SOURCE_CREATE',
                  'CONTENT_CREATE', 'CONTENT_UPDATE')
WHERE r.name = 'CONTRIBUTOR';

-- EDITOR
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM app_role r JOIN app_permission p
    ON p.name IN ('POPULATION_CREATE', 'POPULATION_UPDATE', 'SOURCE_CREATE', 'SOURCE_UPDATE',
                  'CONTENT_CREATE', 'CONTENT_UPDATE', 'VILLAGE_CREATE', 'VILLAGE_UPDATE',
                  'GEOCODING_USE')
WHERE r.name = 'EDITOR';

-- REVIEWER
INSERT INTO app_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM app_role r JOIN app_permission p
    ON p.name IN ('POPULATION_CREATE', 'POPULATION_UPDATE', 'SOURCE_CREATE',
                  'CONTENT_CREATE', 'CONTENT_UPDATE', 'POPULATION_VERIFY', 'CONTENT_VERIFY',
                  'GEOCODING_USE', 'AUDIT_READ')
WHERE r.name = 'REVIEWER';