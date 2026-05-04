-- ── Anomalies table ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS anomalies (
    id                  BIGSERIAL PRIMARY KEY,
    service_name        VARCHAR(100) NOT NULL,
    anomaly_type        VARCHAR(100) NOT NULL,
    severity            VARCHAR(20)  NOT NULL CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    metric_value        DOUBLE PRECISION NOT NULL,
    threshold_value     DOUBLE PRECISION NOT NULL,
    detected_at         TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    time_window         VARCHAR(50) NOT NULL,
    raw_payload         JSONB,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- ── Incidents table ────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS incidents (
    id                  BIGSERIAL PRIMARY KEY,
    idempotency_key     VARCHAR(64) UNIQUE NOT NULL,  -- SHA-256 hash
    anomaly_id          BIGINT REFERENCES anomalies(id),
    service_name        VARCHAR(100) NOT NULL,
    anomaly_type        VARCHAR(100) NOT NULL,
    severity            VARCHAR(20)  NOT NULL,
    status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'INVESTIGATING', 'RESOLVED')),
    ai_rca              TEXT,         -- Claude-generated root cause analysis
    ai_suggestions      TEXT,         -- Claude-generated fix suggestions
    slack_notified      BOOLEAN NOT NULL DEFAULT FALSE,
    resolved_at         TIMESTAMP WITH TIME ZONE,
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

-- ── ShedLock table (distributed job locking) ──────────────────────────────
CREATE TABLE IF NOT EXISTS shedlock (
    name        VARCHAR(64) PRIMARY KEY,
    lock_until  TIMESTAMP(3) NOT NULL,
    locked_at   TIMESTAMP(3) NOT NULL,
    locked_by   VARCHAR(255) NOT NULL
);

-- ── Indexes ────────────────────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_anomalies_service ON anomalies(service_name);
CREATE INDEX IF NOT EXISTS idx_anomalies_detected_at ON anomalies(detected_at);
CREATE INDEX IF NOT EXISTS idx_incidents_status ON incidents(status);
CREATE INDEX IF NOT EXISTS idx_incidents_service ON incidents(service_name);
CREATE INDEX IF NOT EXISTS idx_incidents_created_at ON incidents(created_at);
