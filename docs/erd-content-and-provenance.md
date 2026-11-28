# ERD: Population, Provenance, Content and Users

This diagram covers the tables that are not in [erd-villages.md](erd-villages.md). `VILLAGE` is repeated here only to show the relations.

```mermaid
erDiagram
    VILLAGE ||--o{ POPULATION_RECORDS : has
    VILLAGE ||--o{ LANDMARKS : has
    VILLAGE ||--o{ HISTORICAL_EVENTS : has
    VILLAGE ||--o{ HERITAGE_ITEMS : has
    VILLAGE ||--o{ ECONOMIC_ACTIVITIES : has
    VILLAGE ||--o{ FACILITIES : has

    POPULATION_RECORDS ||--o{ POPULATION_RECORD_SOURCES : cites
    SOURCES ||--o{ POPULATION_RECORD_SOURCES : cited_by

    SOURCES |o--o{ LANDMARKS : references
    SOURCES ||--o{ HISTORICAL_EVENTS : "references (required)"
    SOURCES |o--o{ HERITAGE_ITEMS : references
    SOURCES |o--o{ ECONOMIC_ACTIVITIES : references
    SOURCES |o--o{ FACILITIES : references

    VILLAGE {
        bigint id PK
    }
    POPULATION_RECORDS {
        bigint id PK
        bigint village_id FK
        bigint population
        int reference_year
        date reference_date
        varchar status "DRAFT, VERIFIED, REJECTED"
        text notes
        text rejection_reason
        bigint reviewed_by
        timestamp reviewed_at
        bigint created_by
        bigint updated_by
        bigint version
        timestamp created_at
        timestamp updated_at
    }
    SOURCES {
        bigint id PK
        varchar title
        varchar organization
        varchar source_type "CENSUS, REPORT, OFFICIAL_WEBSITE, RESEARCH, OTHER"
        text url
        date publication_date
        text description
        bigint created_by
        timestamp created_at
        timestamp updated_at
    }
    POPULATION_RECORD_SOURCES {
        bigint population_record_id PK, FK
        bigint source_id PK, FK
        timestamp linked_at
    }
    LANDMARKS {
        bigint id PK
        bigint village_id FK
        varchar name_ar
        varchar name_en
        varchar landmark_type
        text description
        numeric latitude
        numeric longitude
        bigint source_id FK "optional"
        bigint version
        boolean deleted
        varchar created_by
        timestamp created_at
        timestamp updated_at
    }
    HISTORICAL_EVENTS {
        bigint id PK
        bigint village_id FK
        varchar title
        text description
        int event_year
        bigint source_id FK "required"
        bigint version
        boolean deleted
        varchar created_by
        timestamp created_at
        timestamp updated_at
    }
    HERITAGE_ITEMS {
        bigint id PK
        bigint village_id FK
        varchar category "CRAFT, FOOD, PRACTICE, OTHER"
        varchar name
        text description
        bigint source_id FK "optional"
        bigint version
        boolean deleted
        varchar created_by
        timestamp created_at
        timestamp updated_at
    }
    ECONOMIC_ACTIVITIES {
        bigint id PK
        bigint village_id FK
        varchar category "CROP, CRAFT, INDUSTRY, OTHER"
        varchar name
        text description
        bigint source_id FK "optional"
        bigint version
        boolean deleted
        varchar created_by
        timestamp created_at
        timestamp updated_at
    }
    FACILITIES {
        bigint id PK
        bigint village_id FK
        varchar facility_type
        varchar name
        text description
        bigint source_id FK "optional"
        bigint version
        boolean deleted
        varchar created_by
        timestamp created_at
        timestamp updated_at
    }
    AUDIT_LOG {
        bigint id PK
        varchar entity_type "POPULATION_RECORD, VILLAGE, LANDMARK, FACILITY, SOURCE, USER"
        bigint entity_id "no FK, points to any entity"
        varchar action "CREATE, UPDATE, DELETE, VERIFY, REJECT"
        bigint changed_by
        jsonb before_value
        jsonb after_value
        timestamp changed_at
    }
    APP_USER {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role "ADMIN, REVIEWER, EDITOR, CONTRIBUTOR"
        boolean enabled
        bigint version
        timestamp created_at
        timestamp updated_at
    }
```

## Modeling decisions

- **Provenance:** population records can cite several sources through the join table `population_record_sources` (many-to-many; deleting a source that is still cited is blocked with `ON DELETE RESTRICT`). Content tables have a single `source_id`; it is optional, except for `historical_events` where it is required.
- **Conflicting data:** the same village and year can have more than one population record (there is no unique constraint), each with its own sources, a `status` (`DRAFT`, `VERIFIED`, `REJECTED`), a reviewer and a rejection reason. A conflicting value is therefore stored next to the existing one and reviewed, instead of silently overwriting it.
- **Audit:** `audit_log` stores who, when, the action, and the JSON before/after values. `entity_id` has no foreign key on purpose, because one table references several entity types.
- **Soft delete:** content tables use a `deleted` flag, and their indexes are partial (`WHERE deleted = FALSE`). Population records use `status` instead.
- **Optimistic locking:** a `version` column on population, content and user tables; stale updates return 409.
- **Integrity:** `CHECK` constraints enforce enums, coordinate pairs (both or none), non-blank names, `population >= 0` and years between 1800 and 2100.
- **Users:** one role per user (`app_user.role`), passwords stored only as hashes.