
CREATE TABLE population_records (
    id BIGSERIAL PRIMARY KEY,

    village_id BIGINT NOT NULL,
    population BIGINT NOT NULL,

    reference_year INTEGER NOT NULL,
    reference_date DATE,

    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    notes TEXT,

    created_by BIGINT,
    updated_by BIGINT,

    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),

    CONSTRAINT fk_population_village
        FOREIGN KEY (village_id)
        REFERENCES village(id),

    CONSTRAINT chk_population_value
        CHECK (population >= 0),

    CONSTRAINT chk_population_year
        CHECK (reference_year BETWEEN 1800 AND 2100),

    CONSTRAINT chk_population_status
        CHECK (status IN ('DRAFT', 'VERIFIED', 'REJECTED'))
);

CREATE INDEX idx_population_village_year
    ON population_records (village_id, reference_year);

CREATE INDEX idx_population_status
    ON population_records (status);
