-- LLM-чернетки діагностики, сповіщення та сертифікати.

CREATE TABLE diagnostic_proposals (
    id                   UUID PRIMARY KEY,
    tenant_id            UUID NOT NULL REFERENCES tenants (id),
    ticket_id            UUID NOT NULL REFERENCES tickets (id),
    post_id              UUID NOT NULL REFERENCES posts (id),
    instruction_version  INTEGER,
    content              TEXT NOT NULL,
    references_json      JSONB,
    status               VARCHAR(20) NOT NULL DEFAULT 'PROPOSED',
    created_by           UUID REFERENCES users (id),
    decided_by           UUID REFERENCES users (id),
    created_at           TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_at           TIMESTAMPTZ,
    CONSTRAINT chk_diagnostic_proposals_status CHECK (status IN ('PROPOSED', 'APPROVED', 'REJECTED'))
);
CREATE INDEX idx_diagnostic_proposals_ticket ON diagnostic_proposals (ticket_id);

CREATE TABLE notifications (
    id           UUID PRIMARY KEY,
    tenant_id    UUID NOT NULL REFERENCES tenants (id),
    user_id      UUID NOT NULL REFERENCES users (id),
    type         VARCHAR(30) NOT NULL,
    title        VARCHAR(300) NOT NULL,
    message      TEXT,
    entity_type  VARCHAR(50),
    entity_id    UUID,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    read_at      TIMESTAMPTZ
);
CREATE INDEX idx_notifications_user ON notifications (tenant_id, user_id, created_at);

CREATE TABLE certificates (
    id           UUID PRIMARY KEY,
    tenant_id    UUID NOT NULL REFERENCES tenants (id),
    name         VARCHAR(150) NOT NULL,
    type         VARCHAR(20) NOT NULL,
    subject      VARCHAR(300),
    fingerprint  VARCHAR(128),
    valid_from   TIMESTAMPTZ,
    valid_to     TIMESTAMPTZ,
    active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_certificates_type CHECK (type IN ('TLS', 'DEVICE', 'JWT'))
);
CREATE INDEX idx_certificates_tenant ON certificates (tenant_id);
