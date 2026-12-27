-- Налаштування бізнес-логіки замовника (матриця пріоритетів, цільовий час реакції).

CREATE TABLE business_settings (
    tenant_id   UUID PRIMARY KEY REFERENCES tenants (id) ON DELETE CASCADE,
    settings    JSONB        NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
