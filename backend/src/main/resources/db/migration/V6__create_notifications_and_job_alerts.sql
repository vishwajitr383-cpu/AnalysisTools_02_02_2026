CREATE TABLE user_notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type VARCHAR(40) NOT NULL,
    title VARCHAR(180) NOT NULL,
    body VARCHAR(1000) NOT NULL,
    payload_json TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    read_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE job_alerts (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    keywords VARCHAR(500),
    location VARCHAR(160),
    work_mode VARCHAR(20),
    min_salary_lpa NUMERIC(10, 2),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT ck_job_alert_work_mode CHECK (
        work_mode IS NULL OR work_mode IN ('ONSITE', 'HYBRID', 'REMOTE')
    )
);

CREATE TABLE job_alert_deliveries (
    id UUID PRIMARY KEY,
    alert_id UUID NOT NULL REFERENCES job_alerts(id) ON DELETE CASCADE,
    job_id UUID NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    notified_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_job_alert_delivery UNIQUE (alert_id, job_id)
);

CREATE INDEX ix_notifications_user_created ON user_notifications(user_id, created_at DESC);
CREATE INDEX ix_notifications_user_unread ON user_notifications(user_id, read_at);
CREATE INDEX ix_job_alerts_user_active ON job_alerts(user_id, active);
