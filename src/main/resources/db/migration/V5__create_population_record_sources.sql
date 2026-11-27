
CREATE TABLE population_record_sources (
    population_record_id BIGINT NOT NULL,
    source_id BIGINT NOT NULL,

    linked_at TIMESTAMP NOT NULL DEFAULT now(),

    PRIMARY KEY (population_record_id, source_id),

    CONSTRAINT fk_prs_population_record
        FOREIGN KEY (population_record_id)
        REFERENCES population_records(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_prs_source
        FOREIGN KEY (source_id)
        REFERENCES sources(id)
        ON DELETE RESTRICT
);

CREATE INDEX idx_prs_source_id
    ON population_record_sources (source_id);
