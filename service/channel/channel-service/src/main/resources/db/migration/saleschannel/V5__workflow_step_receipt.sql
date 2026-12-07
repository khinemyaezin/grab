CREATE TABLE workflow_step_receipt (
    logical_operation_id varchar(256) not null,
    operation varchar(128) not null,
    phase varchar(32) not null,
    outcome varchar(32) not null,
    payload_json text,
    failure_classification varchar(32) not null,
    error_code varchar(128),
    error_message text,
    recorded_at timestamp(6) with time zone not null,
    primary key (logical_operation_id)
);

CREATE INDEX idx_saleschannel_workflow_step_receipt_recorded
    ON workflow_step_receipt (recorded_at);
