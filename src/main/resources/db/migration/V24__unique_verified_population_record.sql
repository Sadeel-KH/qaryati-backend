-- At most one VERIFIED population record per village and reference year.
-- Partial index: DRAFT, REJECTED and SUPERSEDED records may repeat.
CREATE UNIQUE INDEX uq_population_verified_village_year
    ON population_records (village_id, reference_year)
    WHERE status = 'VERIFIED';