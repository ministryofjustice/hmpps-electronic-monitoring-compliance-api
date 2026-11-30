CREATE TABLE device_activation_evaluation_schedule (
    device_activation_id BIGINT PRIMARY KEY
        REFERENCES device_activation(id),

    next_evaluation_at TIMESTAMPTZ NOT NULL,

    claimed_until TIMESTAMPTZ,
    claim_token UUID,

    CONSTRAINT device_activation_evaluation_schedule_claim_consistent
        CHECK (
            (claimed_until IS NULL AND claim_token IS NULL)
                OR
            (claimed_until IS NOT NULL AND claim_token IS NOT NULL)
            )
);

CREATE INDEX device_activation_evaluation_schedule_due_idx
    ON device_activation_evaluation_schedule (next_evaluation_at);