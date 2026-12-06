-- Allow SUPERSEDED status for corrected population records
ALTER TABLE population_records
    DROP CONSTRAINT chk_population_status;

ALTER TABLE population_records
    ADD CONSTRAINT chk_population_status
    CHECK (status IN ('DRAFT', 'VERIFIED', 'REJECTED', 'SUPERSEDED'));