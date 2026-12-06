
# ERD: Villages & Identity

```mermaid
erDiagram
    GOVERNORATE ||--o{ LOCAL_AUTHORITY : has
    GOVERNORATE ||--o{ VILLAGE : contains
    LOCAL_AUTHORITY ||--o{ VILLAGE : administers
    VILLAGE ||--o{ VILLAGE_NAME : has
    VILLAGE ||--o{ VILLAGE_RELATION : has
    VILLAGE |o--o{ VILLAGE_RELATION : related_to

    VILLAGE ||--o{ VILLAGE_SOURCES : cites
    SOURCES ||--o{ VILLAGE_SOURCES : supports

    VILLAGE_NAME ||--o{ VILLAGE_NAME_SOURCES : cites
    SOURCES ||--o{ VILLAGE_NAME_SOURCES : supports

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

    SOURCES {
        bigint id PK
        varchar title
        varchar organization
        varchar source_type
        text url
        date publication_date
        text description
        bigint created_by
        timestamp created_at
        timestamp updated_at
    }

    VILLAGE_SOURCES {
        bigint village_id PK, FK
        bigint source_id PK, FK
        varchar information_type PK
        timestamp linked_at
    }

    VILLAGE_NAME_SOURCES {
        bigint village_name_id PK, FK
        bigint source_id PK, FK
        timestamp linked_at
    }
```

## Modeling decisions

- Governorate and local authority are separate tables (no free text), so filtering is exact.
- Alternative, former and historical names live in `village_name`, with a type.
- A relation points to another village or to a named place; a CHECK constraint requires one of them and forbids self-relation.
- Coordinates must be both present or both null (CHECK).
- `version` gives optimistic locking; `deleted` gives soft delete.
- Village sources are linked through `village_sources`, with `information_type` identifying the information supported by each source.
- Alternative and historical village names can have their own supporting sources through `village_name_sources`.
- Source deletion is restricted while source links exist; village and village-name deletion cascades to their respective links.
- Tables owned by other modules (population, sources, audit log, content)
  reference `village.id` only.

See also [erd-content-and-provenance.md](erd-content-and-provenance.md) for the remaining tables.
