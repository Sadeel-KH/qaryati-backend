ALTER TABLE audit_log
    DROP CONSTRAINT chk_audit_log_entity_type;

ALTER TABLE audit_log
    ADD CONSTRAINT chk_audit_log_entity_type
    CHECK (entity_type IN (
        'POPULATION_RECORD',
        'VILLAGE',
        'LANDMARK',
        'HISTORICAL_EVENT',
        'HERITAGE_ITEM',
        'ECONOMIC_ACTIVITY',
        'FACILITY',
        'SOURCE',
        'USER'
    ));