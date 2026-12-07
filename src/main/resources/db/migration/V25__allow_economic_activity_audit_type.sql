ALTER TABLE audit_log DROP CONSTRAINT chk_audit_log_entity_type;

ALTER TABLE audit_log ADD CONSTRAINT chk_audit_log_entity_type
    CHECK (entity_type::text = ANY (ARRAY[
        'POPULATION_RECORD', 'VILLAGE', 'LANDMARK', 'FACILITY', 'SOURCE',
        'USER', 'HISTORICAL_EVENT', 'HERITAGE_ITEM', 'ECONOMIC_ACTIVITY'
    ]::text[]));