```mermaid
erDiagram
    APP_USER ||--o{ APP_USER_ROLE : has
    APP_ROLE ||--o{ APP_USER_ROLE : assigned
    APP_ROLE ||--o{ APP_ROLE_PERMISSION : grants
    APP_PERMISSION ||--o{ APP_ROLE_PERMISSION : granted
    APP_USER ||--o{ REFRESH_TOKEN : owns

    APP_USER { bigint id PK
               varchar email UK
               varchar password_hash
               varchar status
               timestamp created_at
               bigint version }
    APP_ROLE { bigint id PK
               varchar name UK }
    APP_PERMISSION { bigint id PK
                     varchar name UK }
    REFRESH_TOKEN { bigint id PK
                    bigint user_id FK
                    varchar token_hash UK
                    varchar family_id
                    timestamp expires_at
                    timestamp revoked_at }
```
Modeling notes: many-to-many user-role and role-permission with composite keys; email is unique and
normalized (lower-case); only the hash of a refresh token is stored; `family_id` groups rotations of one login.
Audit rows reference users by id (`audit_log.changed_by`) without a foreign key, so history survives user changes.