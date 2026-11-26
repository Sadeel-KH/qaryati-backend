ALTER TABLE audit_log
    DROP CONSTRAINT chk_audit_log_action;

ALTER TABLE audit_log
    ADD CONSTRAINT chk_audit_log_action
        CHECK (action IN ('CREATE', 'UPDATE', 'DELETE', 'VERIFY', 'REJECT'));
