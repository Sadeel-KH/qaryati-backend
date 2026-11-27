
CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,

    entity_type VARCHAR(50) NOT NULL,
    entity_id BIGINT NOT NULL,

    action VARCHAR(20) NOT NULL,

    changed_by BIGINT,

    before_value JSONB,
    after_value JSONB,

    changed_at TIMESTAMP NOT NULL DEFAULT now(),

    CONSTRAINT chk_audit_log_action
        CHECK (action IN ('CREATE', 'UPDATE', 'DELETE', 'VERIFY')),

    CONSTRAINT chk_audit_log_entity_type
        CHECK (entity_type IN (
            'POPULATION_RECORD',
            'VILLAGE',
            'LANDMARK',
            'FACILITY',
            'SOURCE',
            'USER'
        ))
);

CREATE INDEX idx_audit_log_entity
    ON audit_log (entity_type, entity_id);

CREATE INDEX idx_audit_log_changed_at
    ON audit_log (changed_at);

CREATE INDEX idx_audit_log_changed_by
    ON audit_log (changed_by);
