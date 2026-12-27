-- SLA-трекінг: час першої реакції на заявку (призначення виконавця).

ALTER TABLE tickets ADD COLUMN first_response_at TIMESTAMPTZ;

UPDATE tickets SET first_response_at = updated_at
WHERE assignee_id IS NOT NULL AND first_response_at IS NULL;
