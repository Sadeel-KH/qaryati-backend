CREATE TABLE village (
    id              BIGSERIAL PRIMARY KEY,
    name_ar         VARCHAR(150) NOT NULL,
    name_en         VARCHAR(150),
    name_origin     TEXT,
    governorate     VARCHAR(100) NOT NULL,
    municipality    VARCHAR(150),
    latitude        NUMERIC(9,6),
    longitude       NUMERIC(9,6),
    elevation_m     INTEGER,
    area_dunums     NUMERIC(12,2),
    overview        TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now(),
    CONSTRAINT chk_village_lat CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_village_lng CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
);

CREATE INDEX idx_village_name_ar ON village (name_ar);
CREATE INDEX idx_village_governorate ON village (governorate);