-- Governorates
CREATE TABLE governorate (
    id        BIGSERIAL PRIMARY KEY,
    name_ar   VARCHAR(100) NOT NULL,
    name_en   VARCHAR(100),
    CONSTRAINT uq_governorate_name_ar UNIQUE (name_ar)
);

INSERT INTO governorate (name_ar, name_en) VALUES
    ('جنين','Jenin'),('طوباس','Tubas'),('طولكرم','Tulkarm'),('نابلس','Nablus'),
    ('قلقيلية','Qalqilya'),('سلفيت','Salfit'),('رام الله والبيرة','Ramallah and Al-Bireh'),
    ('أريحا والأغوار','Jericho and Al-Aghwar'),('القدس','Jerusalem'),('بيت لحم','Bethlehem'),
    ('الخليل','Hebron'),('شمال غزة','North Gaza'),('غزة','Gaza'),
    ('دير البلح','Deir al-Balah'),('خان يونس','Khan Yunis'),('رفح','Rafah');

-- Local authorities
CREATE TABLE local_authority (
    id              BIGSERIAL PRIMARY KEY,
    name_ar         VARCHAR(150) NOT NULL,
    name_en         VARCHAR(150),
    type            VARCHAR(30)  NOT NULL,
    governorate_id  BIGINT       NOT NULL REFERENCES governorate (id),
    CONSTRAINT ck_local_authority_type
        CHECK (type IN ('MUNICIPALITY','VILLAGE_COUNCIL','LOCAL_COUNCIL')),
    CONSTRAINT uq_local_authority UNIQUE (name_ar, governorate_id)
);

-- Restructure village
ALTER TABLE village
    ADD COLUMN governorate_id       BIGINT REFERENCES governorate (id),
    ADD COLUMN local_authority_id   BIGINT REFERENCES local_authority (id),
    ADD COLUMN name_origin_source   VARCHAR(500),
    ADD COLUMN location_description TEXT,
    ADD COLUMN version              BIGINT  NOT NULL DEFAULT 0,
    ADD COLUMN deleted              BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN created_by           VARCHAR(100);

-- Migrate existing text governorate values
INSERT INTO governorate (name_ar)
SELECT DISTINCT trim(v.governorate) FROM village v
WHERE trim(v.governorate) NOT IN (SELECT name_ar FROM governorate);

UPDATE village v SET governorate_id = g.id
FROM governorate g WHERE g.name_ar = trim(v.governorate);

ALTER TABLE village ALTER COLUMN governorate_id SET NOT NULL;
ALTER TABLE village DROP COLUMN governorate;
ALTER TABLE village DROP COLUMN municipality;

ALTER TABLE village
    ADD CONSTRAINT ck_village_coords_pair CHECK ((latitude IS NULL) = (longitude IS NULL)),
    ADD CONSTRAINT ck_village_area CHECK (area_dunums IS NULL OR area_dunums > 0),
    ADD CONSTRAINT ck_village_name_ar_nonblank CHECK (length(trim(name_ar)) > 0);

DROP INDEX IF EXISTS idx_village_governorate;
CREATE INDEX idx_village_governorate_id ON village (governorate_id) WHERE deleted = FALSE;
CREATE INDEX idx_village_local_authority ON village (local_authority_id);
CREATE INDEX idx_village_name_en ON village (lower(name_en));

-- Alternative / historical names
CREATE TABLE village_name (
    id          BIGSERIAL PRIMARY KEY,
    village_id  BIGINT       NOT NULL REFERENCES village (id) ON DELETE CASCADE,
    name        VARCHAR(150) NOT NULL,
    name_type   VARCHAR(30)  NOT NULL,
    language    VARCHAR(10),
    notes       TEXT,
    CONSTRAINT ck_village_name_type CHECK (
        name_type IN ('ALTERNATIVE_SPELLING','TRANSLITERATION','FORMER','HISTORICAL')),
    CONSTRAINT uq_village_name UNIQUE (village_id, name, name_type)
);
CREATE INDEX idx_village_name_village ON village_name (village_id);
CREATE INDEX idx_village_name_name ON village_name (name);

-- Geographic relations
CREATE TABLE village_relation (
    id                 BIGSERIAL PRIMARY KEY,
    village_id         BIGINT       NOT NULL REFERENCES village (id) ON DELETE CASCADE,
    related_village_id BIGINT       REFERENCES village (id) ON DELETE SET NULL,
    related_place_name VARCHAR(150),
    relation_type      VARCHAR(30)  NOT NULL,
    distance_km        NUMERIC(7,2),
    CONSTRAINT ck_relation_type CHECK (relation_type IN ('NEIGHBOR','NEAREST_CITY','NEARBY')),
    CONSTRAINT ck_relation_target CHECK (related_village_id IS NOT NULL OR related_place_name IS NOT NULL),
    CONSTRAINT ck_relation_not_self CHECK (related_village_id IS NULL OR related_village_id <> village_id),
    CONSTRAINT ck_relation_distance CHECK (distance_km IS NULL OR distance_km >= 0)
);
CREATE INDEX idx_village_relation_village ON village_relation (village_id);
CREATE INDEX idx_village_relation_related ON village_relation (related_village_id);