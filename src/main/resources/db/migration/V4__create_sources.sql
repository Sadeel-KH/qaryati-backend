
CREATE TABLE sources (
    id BIGSERIAL PRIMARY KEY,

    title VARCHAR(255) NOT NULL,
    organization VARCHAR(200),

    source_type VARCHAR(50),
    url TEXT,
    publication_date DATE,

    description TEXT,

    created_by BIGINT,

    created_at TIMESTAMP NOT NULL DEFAULT now(),
    updated_at TIMESTAMP NOT NULL DEFAULT now(),

    CONSTRAINT chk_source_type
        CHECK (
            source_type IS NULL
            OR source_type IN (
                'CENSUS',
                'REPORT',
                'OFFICIAL_WEBSITE',
                'RESEARCH',
                'OTHER'
            )
        )
);

CREATE INDEX idx_sources_title
    ON sources (title);

CREATE INDEX idx_sources_organization
    ON sources (organization);
