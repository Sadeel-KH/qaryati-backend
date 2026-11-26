-- Landmarks and heritage sites
CREATE TABLE landmarks (
    id            BIGSERIAL PRIMARY KEY,
    village_id    BIGINT       NOT NULL REFERENCES village (id),
    name_ar       VARCHAR(200) NOT NULL,
    name_en       VARCHAR(200),
    landmark_type VARCHAR(30)  NOT NULL,
    description   TEXT,
    latitude      NUMERIC(9,6),
    longitude     NUMERIC(9,6),
    source_id     BIGINT REFERENCES sources (id),
    version       BIGINT       NOT NULL DEFAULT 0,
    deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by    VARCHAR(100),
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_landmark_type CHECK (landmark_type IN
        ('HERITAGE_SITE','ARCHAEOLOGICAL','TRADITIONAL_BUILDING','SPRING','RELIGIOUS','VIEWPOINT','OTHER')),
    CONSTRAINT ck_landmark_coords_pair CHECK ((latitude IS NULL) = (longitude IS NULL)),
    CONSTRAINT ck_landmark_name_nonblank CHECK (length(trim(name_ar)) > 0)
);
CREATE INDEX idx_landmarks_village ON landmarks (village_id) WHERE deleted = FALSE;

-- Historical events / timeline (source is mandatory)
CREATE TABLE historical_events (
    id          BIGSERIAL PRIMARY KEY,
    village_id  BIGINT       NOT NULL REFERENCES village (id),
    title       VARCHAR(250) NOT NULL,
    description TEXT,
    event_year  INTEGER,
    source_id   BIGINT       NOT NULL REFERENCES sources (id),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by  VARCHAR(100),
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_event_title_nonblank CHECK (length(trim(title)) > 0)
);
CREATE INDEX idx_events_village ON historical_events (village_id, event_year) WHERE deleted = FALSE;

-- Cultural heritage (crafts, foods, practices)
CREATE TABLE heritage_items (
    id          BIGSERIAL PRIMARY KEY,
    village_id  BIGINT       NOT NULL REFERENCES village (id),
    category    VARCHAR(30)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    source_id   BIGINT REFERENCES sources (id),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by  VARCHAR(100),
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_heritage_category CHECK (category IN ('CRAFT','FOOD','PRACTICE','OTHER'))
);
CREATE INDEX idx_heritage_village ON heritage_items (village_id) WHERE deleted = FALSE;

-- Agriculture and local economy
CREATE TABLE economic_activities (
    id          BIGSERIAL PRIMARY KEY,
    village_id  BIGINT       NOT NULL REFERENCES village (id),
    category    VARCHAR(30)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    source_id   BIGINT REFERENCES sources (id),
    version     BIGINT       NOT NULL DEFAULT 0,
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by  VARCHAR(100),
    created_at  TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_economy_category CHECK (category IN ('CROP','CRAFT','INDUSTRY','OTHER'))
);
CREATE INDEX idx_economy_village ON economic_activities (village_id) WHERE deleted = FALSE;

-- Public facilities (supporting context only)
CREATE TABLE facilities (
    id            BIGSERIAL PRIMARY KEY,
    village_id    BIGINT       NOT NULL REFERENCES village (id),
    facility_type VARCHAR(30)  NOT NULL,
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    source_id     BIGINT REFERENCES sources (id),
    version       BIGINT       NOT NULL DEFAULT 0,
    deleted       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_by    VARCHAR(100),
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now(),
    CONSTRAINT ck_facility_type CHECK (facility_type IN
        ('SCHOOL','CLINIC','LIBRARY','COMMUNITY_CENTER','PARK','SPORTS','OTHER'))
);
CREATE INDEX idx_facilities_village ON facilities (village_id) WHERE deleted = FALSE;