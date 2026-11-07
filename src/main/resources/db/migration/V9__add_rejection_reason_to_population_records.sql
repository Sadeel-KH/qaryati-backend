
ALTER TABLE population_records
    ADD COLUMN rejection_reason TEXT,
    ADD COLUMN reviewed_by BIGINT,
    ADD COLUMN reviewed_at TIMESTAMP;
