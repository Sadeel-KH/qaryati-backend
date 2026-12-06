
-- Link villages to their supporting sources
CREATE TABLE village_sources (
    village_id BIGINT NOT NULL,
    source_id BIGINT NOT NULL,
    information_type VARCHAR(30) NOT NULL,

    linked_at TIMESTAMP NOT NULL DEFAULT now(),

    CONSTRAINT pk_village_sources
        PRIMARY KEY (village_id, source_id, information_type),

    CONSTRAINT fk_vs_village
        FOREIGN KEY (village_id)
        REFERENCES village(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_vs_source
        FOREIGN KEY (source_id)
        REFERENCES sources(id)
        ON DELETE RESTRICT,

    CONSTRAINT ck_vs_information_type
        CHECK (information_type IN (
            'NAME_ORIGIN',
            'OVERVIEW',
            'LOCATION',
            'GEOGRAPHY',
            'OTHER'
        ))
);

CREATE INDEX idx_vs_source_id
    ON village_sources (source_id);


-- Link alternative and historical village names to sources
CREATE TABLE village_name_sources (
    village_name_id BIGINT NOT NULL,
    source_id BIGINT NOT NULL,

    linked_at TIMESTAMP NOT NULL DEFAULT now(),

    CONSTRAINT pk_village_name_sources
        PRIMARY KEY (village_name_id, source_id),

    CONSTRAINT fk_vns_village_name
        FOREIGN KEY (village_name_id)
        REFERENCES village_name(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_vns_source
        FOREIGN KEY (source_id)
        REFERENCES sources(id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_vns_source_id
    ON village_name_sources (source_id);
