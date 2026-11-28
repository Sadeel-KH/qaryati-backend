# ERD: Villages & Identity

```mermaid
erDiagram
    GOVERNORATE ||--o{ LOCAL_AUTHORITY : has
    GOVERNORATE ||--o{ VILLAGE : contains
    LOCAL_AUTHORITY ||--o{ VILLAGE : administers
    VILLAGE ||--o{ VILLAGE_NAME : has
    VILLAGE ||--o{ VILLAGE_RELATION : has
    VILLAGE |o--o{ VILLAGE_RELATION : related_to

    GOVERNORATE {
        bigint id PK
        varchar name_ar UK
        varchar name_en
    }
    LOCAL_AUTHORITY {
        bigint id PK
        varchar name_ar
        varchar name_en
        varchar type
        bigint governorate_id FK
    }
    VILLAGE {
        bigint id PK
        varchar name_ar
        varchar name_en
        text name_origin
        varchar name_origin_source
        bigint governorate_id FK
        bigint local_authority_id FK
        numeric latitude
        numeric longitude
        text location_description
        int elevation_m
        numeric area_dunums
        text overview
        bigint version
        boolean deleted
        timestamp created_at
        timestamp updated_at
        varchar created_by
    }
    VILLAGE_NAME {
        bigint id PK
        bigint village_id FK
        varchar name
        varchar name_type
        varchar language
        text notes
    }
    VILLAGE_RELATION {
        bigint id PK
        bigint village_id FK
        bigint related_village_id FK
        varchar related_place_name
        varchar relation_type
        numeric distance_km
    }
```

## Modeling decisions
- Governorate and local authority are separate tables (no free text), so
  filtering is exact and typos are impossible.
- Alternative, former and historical names live in `village_name`, with a type.
- A relation points to another village or to a named place (a city that is not
  a village); a CHECK constraint requires one of them and forbids self-relation.
- Coordinates must be both present or both null (CHECK).
- `version` gives optimistic locking; `deleted` gives soft delete.
- Tables owned by other modules (population, sources, audit log, content)
  reference `village.id` only.

See also [erd-content-and-provenance.md](erd-content-and-provenance.md) for the remaining tables.