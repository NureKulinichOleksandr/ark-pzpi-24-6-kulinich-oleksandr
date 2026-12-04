
CREATE TABLE tenants (
    id          UUID PRIMARY KEY,
    code        VARCHAR(50)  NOT NULL UNIQUE,
    name        VARCHAR(200) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE users (
    id             UUID PRIMARY KEY,
    tenant_id      UUID         NOT NULL REFERENCES tenants (id),
    email          VARCHAR(255) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    full_name      VARCHAR(200) NOT NULL,
    role           VARCHAR(20)  NOT NULL,
    locale         VARCHAR(10)  NOT NULL DEFAULT 'uk',
    time_zone      VARCHAR(50)  NOT NULL DEFAULT 'Europe/Kyiv',
    unit_system    VARCHAR(10)  NOT NULL DEFAULT 'METRIC',
    enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    consent_at     TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'DISPATCHER', 'TECHNICIAN', 'CUSTOMER')),
    CONSTRAINT chk_users_units CHECK (unit_system IN ('METRIC', 'IMPERIAL'))
);

CREATE TABLE sites (
    id           UUID PRIMARY KEY,
    tenant_id    UUID         NOT NULL REFERENCES tenants (id),
    name         VARCHAR(200) NOT NULL,
    address      VARCHAR(300),
    criticality  VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',
    time_zone    VARCHAR(50)  NOT NULL DEFAULT 'Europe/Kyiv',
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_sites_criticality CHECK (criticality IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);

CREATE TABLE threshold_profiles (
    id               UUID PRIMARY KEY,
    tenant_id        UUID        NOT NULL REFERENCES tenants (id),
    name             VARCHAR(100) NOT NULL,
    temp_min_c       NUMERIC(6, 2) NOT NULL,
    temp_max_c       NUMERIC(6, 2) NOT NULL,
    voltage_min_v    NUMERIC(6, 2) NOT NULL,
    offline_minutes  INTEGER     NOT NULL,
    stable_minutes   INTEGER     NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_thresholds_temp CHECK (temp_min_c < temp_max_c),
    CONSTRAINT chk_thresholds_offline CHECK (offline_minutes > 0),
    CONSTRAINT chk_thresholds_stable CHECK (stable_minutes > 0)
);

CREATE TABLE posts (
    id                    UUID PRIMARY KEY,
    tenant_id             UUID         NOT NULL REFERENCES tenants (id),
    site_id               UUID         NOT NULL REFERENCES sites (id),
    threshold_profile_id  UUID         REFERENCES threshold_profiles (id),
    name                  VARCHAR(200) NOT NULL,
    serial_number         VARCHAR(100) NOT NULL,
    model                 VARCHAR(100),
    device_key_hash       VARCHAR(64)  NOT NULL,
    status                VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    firmware_version      VARCHAR(50),
    installed_at          TIMESTAMPTZ,
    last_seen_at          TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_posts_status CHECK (status IN ('ACTIVE', 'MAINTENANCE', 'RETIRED')),
    CONSTRAINT uq_posts_serial UNIQUE (tenant_id, serial_number)
);

CREATE TABLE instructions (
    id          UUID PRIMARY KEY,
    post_id     UUID NOT NULL UNIQUE REFERENCES posts (id) ON DELETE CASCADE,
    content     TEXT NOT NULL,
    version     INTEGER NOT NULL DEFAULT 1,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE service_windows (
    id           UUID PRIMARY KEY,
    site_id      UUID NOT NULL REFERENCES sites (id) ON DELETE CASCADE,
    day_of_week  SMALLINT NOT NULL,
    start_time   TIME NOT NULL,
    end_time     TIME NOT NULL,
    valid_from   DATE,
    valid_to     DATE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_windows_dow CHECK (day_of_week BETWEEN 1 AND 7),
    CONSTRAINT chk_windows_time CHECK (start_time < end_time)
);

CREATE TABLE tickets (
    id                       UUID PRIMARY KEY,
    tenant_id                UUID NOT NULL REFERENCES tenants (id),
    post_id                  UUID NOT NULL REFERENCES posts (id),
    site_id                  UUID NOT NULL REFERENCES sites (id),
    type                     VARCHAR(30) NOT NULL,
    status                   VARCHAR(30) NOT NULL DEFAULT 'NEW',
    priority                 VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    title                    VARCHAR(300) NOT NULL,
    description              TEXT,
    created_by               UUID REFERENCES users (id),
    assignee_id              UUID REFERENCES users (id),
    target_response_minutes  INTEGER,
    due_at                   TIMESTAMPTZ,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT now(),
    closed_at                TIMESTAMPTZ,
    CONSTRAINT chk_tickets_type CHECK (type IN ('OFFLINE', 'OVERHEAT', 'UNDERVOLTAGE', 'MANUAL')),
    CONSTRAINT chk_tickets_status CHECK (status IN
        ('NEW', 'ASSIGNED', 'SCHEDULED', 'IN_PROGRESS', 'AWAITING_VERIFICATION', 'DONE', 'CANCELLED')),
    CONSTRAINT chk_tickets_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);
-- Одна відкрита заявка певного типу на пост
CREATE UNIQUE INDEX uq_tickets_open_post_type ON tickets (post_id, type)
    WHERE status NOT IN ('DONE', 'CANCELLED');

CREATE TABLE visits (
    id              UUID PRIMARY KEY,
    tenant_id       UUID NOT NULL REFERENCES tenants (id),
    ticket_id       UUID NOT NULL REFERENCES tickets (id),
    post_id         UUID NOT NULL REFERENCES posts (id),
    technician_id   UUID NOT NULL REFERENCES users (id),
    status          VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    scheduled_start TIMESTAMPTZ,
    scheduled_end   TIMESTAMPTZ,
    started_at      TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_visits_status CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);

CREATE TABLE self_tests (
    id              UUID PRIMARY KEY,
    tenant_id       UUID NOT NULL REFERENCES tenants (id),
    post_id         UUID NOT NULL REFERENCES posts (id),
    visit_id        UUID REFERENCES visits (id),
    trigger_source  VARCHAR(20) NOT NULL,
    verdict         VARCHAR(10) NOT NULL,
    started_at      TIMESTAMPTZ NOT NULL,
    finished_at     TIMESTAMPTZ NOT NULL,
    received_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_self_tests_verdict CHECK (verdict IN ('PASS', 'WARN', 'FAIL')),
    CONSTRAINT chk_self_tests_trigger CHECK (trigger_source IN ('BUTTON', 'BLE', 'SERVER'))
);

CREATE TABLE self_test_checks (
    id               UUID PRIMARY KEY,
    self_test_id     UUID NOT NULL REFERENCES self_tests (id) ON DELETE CASCADE,
    name             VARCHAR(50) NOT NULL,
    result           VARCHAR(10) NOT NULL,
    critical         BOOLEAN NOT NULL DEFAULT FALSE,
    measured_value   NUMERIC(12, 4),
    threshold_value  NUMERIC(12, 4),
    details          VARCHAR(500),
    CONSTRAINT chk_checks_result CHECK (result IN ('PASS', 'WARN', 'FAIL'))
);

CREATE TABLE telemetry_batches (
    id                 UUID PRIMARY KEY,
    tenant_id          UUID NOT NULL REFERENCES tenants (id),
    post_id            UUID NOT NULL REFERENCES posts (id),
    device_sent_at     TIMESTAMPTZ,
    received_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    measurement_count  INTEGER NOT NULL
);

CREATE TABLE telemetry_measurements (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    batch_id       UUID NOT NULL REFERENCES telemetry_batches (id) ON DELETE CASCADE,
    post_id        UUID NOT NULL REFERENCES posts (id),
    tenant_id      UUID NOT NULL REFERENCES tenants (id),
    measured_at    TIMESTAMPTZ NOT NULL,
    temperature_c  NUMERIC(6, 2),
    voltage_v      NUMERIC(6, 2),
    rssi           INTEGER,
    online         BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE daily_aggregates (
    id                UUID PRIMARY KEY,
    post_id           UUID NOT NULL REFERENCES posts (id),
    tenant_id         UUID NOT NULL REFERENCES tenants (id),
    aggregate_date    DATE NOT NULL,
    avg_temp_c        NUMERIC(6, 2),
    min_temp_c        NUMERIC(6, 2),
    max_temp_c        NUMERIC(6, 2),
    avg_voltage_v     NUMERIC(6, 2),
    min_voltage_v     NUMERIC(6, 2),
    max_voltage_v     NUMERIC(6, 2),
    sample_count      INTEGER NOT NULL DEFAULT 0,
    downtime_minutes  INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT uq_aggregates_post_date UNIQUE (post_id, aggregate_date)
);

CREATE TABLE audit_log (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tenant_id    UUID REFERENCES tenants (id),
    user_id      UUID REFERENCES users (id),
    action       VARCHAR(50) NOT NULL,
    entity_type  VARCHAR(50),
    entity_id    UUID,
    details      JSONB,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
