-- Демонстраційні дані для стенда SensorDesk
-- Пароль усіх демо-користувачів: Passw0rd!
-- Ключі пристроїв: sensordesk-demo-key-001/002/003 (SHA-256 у posts.device_key_hash)

INSERT INTO tenants (id, code, name) VALUES
    ('11111111-1111-1111-1111-111111111111', 'demo', 'Демо-замовник SensorDesk'),
    ('11111111-1111-1111-1111-111111111112', 'other', 'Інший замовник (ізоляція даних)');

INSERT INTO users (id, tenant_id, email, password_hash, full_name, role, consent_at) VALUES
    ('22222222-2222-2222-2222-222222222221', '11111111-1111-1111-1111-111111111111',
     'admin@sensordesk.local', '$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2',
     'Олександр Адміністратор', 'ADMIN', now()),
    ('22222222-2222-2222-2222-222222222222', '11111111-1111-1111-1111-111111111111',
     'dispatcher@sensordesk.local', '$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2',
     'Дарина Диспетчер', 'DISPATCHER', now()),
    ('22222222-2222-2222-2222-222222222223', '11111111-1111-1111-1111-111111111111',
     'technician@sensordesk.local', '$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2',
     'Тарас Технік', 'TECHNICIAN', now()),
    ('22222222-2222-2222-2222-222222222224', '11111111-1111-1111-1111-111111111111',
     'customer@sensordesk.local', '$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2',
     'Катерина Замовник', 'CUSTOMER', now()),
    ('22222222-2222-2222-2222-222222222225', '11111111-1111-1111-1111-111111111112',
     'other@sensordesk.local', '$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2',
     'Іван Інший', 'ADMIN', now());

INSERT INTO sites (id, tenant_id, name, address, criticality) VALUES
    ('33333333-3333-3333-3333-333333333331', '11111111-1111-1111-1111-111111111111',
     'Серверне приміщення ЦОД-1', 'м. Харків, вул. Науки, 14', 'CRITICAL'),
    ('33333333-3333-3333-3333-333333333332', '11111111-1111-1111-1111-111111111112',
     'Склад іншого замовника', 'м. Київ, вул. Польова, 2', 'LOW');

INSERT INTO threshold_profiles (id, tenant_id, name, temp_min_c, temp_max_c, voltage_min_v, offline_minutes, stable_minutes) VALUES
    ('44444444-4444-4444-4444-444444444441', '11111111-1111-1111-1111-111111111111',
     'Стандартний профіль', 5.00, 40.00, 11.50, 5, 10);

INSERT INTO posts (id, tenant_id, site_id, threshold_profile_id, name, serial_number, model, device_key_hash, status, firmware_version, installed_at, last_seen_at) VALUES
    ('55555555-5555-5555-5555-555555555551', '11111111-1111-1111-1111-111111111111',
     '33333333-3333-3333-3333-333333333331', '44444444-4444-4444-4444-444444444441',
     'Пост температури ЦОД-1/А', 'SD-001', 'ESP32-S3', '048e5049c5f92ca53beeb028ffa0b326552a5141c920395ff7e3c8664c412413',
     'ACTIVE', '1.0.0', now() - interval '30 days', now()),
    ('55555555-5555-5555-5555-555555555552', '11111111-1111-1111-1111-111111111111',
     '33333333-3333-3333-3333-333333333331', '44444444-4444-4444-4444-444444444441',
     'Пост живлення ЦОД-1/Б', 'SD-002', 'ESP32-S3', '8526b5ea06df95c1ae3ad5d187bc037321068063fe97763849e1556530f9c2a3',
     'ACTIVE', '1.0.0', now() - interval '30 days', now() - interval '2 minutes'),
    ('55555555-5555-5555-5555-555555555553', '11111111-1111-1111-1111-111111111111',
     '33333333-3333-3333-3333-333333333331', '44444444-4444-4444-4444-444444444441',
     'Пост температури ЦОД-1/В', 'SD-003', 'ESP32-S3', '907b6d1224358938aacfde8e2590be4d626cda9000470f35c10d346085978236',
     'MAINTENANCE', '1.0.0', now() - interval '20 days', now() - interval '1 hour');

INSERT INTO instructions (id, post_id, content) VALUES
    ('66666666-6666-6666-6666-666666666661', '55555555-5555-5555-5555-555555555551',
     'Інструкція поста SD-001. 1) Перевірити живлення 12 В. 2) Оглянути датчик температури. 3) Перезавантажити вузол. 4) Запустити самотест.');

INSERT INTO service_windows (id, site_id, day_of_week, start_time, end_time) VALUES
    ('77777777-7777-7777-7777-777777777771', '33333333-3333-3333-3333-333333333331', 1, '09:00', '18:00'),
    ('77777777-7777-7777-7777-777777777772', '33333333-3333-3333-3333-333333333331', 3, '09:00', '18:00'),
    ('77777777-7777-7777-7777-777777777773', '33333333-3333-3333-3333-333333333331', 5, '09:00', '18:00');

INSERT INTO tickets (id, tenant_id, post_id, site_id, type, status, priority, title, description, created_by, assignee_id, target_response_minutes, due_at) VALUES
    ('88888888-8888-8888-8888-888888888881', '11111111-1111-1111-1111-111111111111',
     '55555555-5555-5555-5555-555555555553', '33333333-3333-3333-3333-333333333331',
     'MANUAL', 'NEW', 'MEDIUM', 'Планове обслуговування поста SD-003',
     'Планова заміна елемента живлення.', '22222222-2222-2222-2222-222222222222',
     NULL, 240, now() + interval '4 hours'),
    ('88888888-8888-8888-8888-888888888882', '11111111-1111-1111-1111-111111111111',
     '55555555-5555-5555-5555-555555555552', '33333333-3333-3333-3333-333333333331',
     'OFFLINE', 'ASSIGNED', 'HIGH', 'Пост SD-002 недоступний',
     'Втрата зв''язку понад 5 хвилин.', '22222222-2222-2222-2222-222222222222',
     '22222222-2222-2222-2222-222222222223', 60, now() + interval '1 hour');

INSERT INTO visits (id, tenant_id, ticket_id, post_id, technician_id, status, scheduled_start, scheduled_end) VALUES
    ('99999999-9999-9999-9999-999999999991', '11111111-1111-1111-1111-111111111111',
     '88888888-8888-8888-8888-888888888882', '55555555-5555-5555-5555-555555555552',
     '22222222-2222-2222-2222-222222222223', 'PLANNED', now() + interval '2 hours', now() + interval '3 hours');

INSERT INTO self_tests (id, tenant_id, post_id, visit_id, trigger_source, verdict, started_at, finished_at) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', '11111111-1111-1111-1111-111111111111',
     '55555555-5555-5555-5555-555555555551', NULL, 'BUTTON', 'PASS',
     now() - interval '10 minutes', now() - interval '9 minutes');

INSERT INTO self_test_checks (id, self_test_id, name, result, critical, measured_value, threshold_value, details) VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa11', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', 'identity', 'PASS', TRUE, NULL, NULL, 'Ідентифікатор і час коректні'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa12', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', 'temperature', 'PASS', TRUE, 24.5000, 40.0000, 'Температура в нормі'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa13', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', 'voltage', 'PASS', TRUE, 12.1000, 11.5000, 'Напруга в нормі'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa14', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', 'connectivity', 'PASS', FALSE, -52.0000, -80.0000, 'RSSI достатній'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa15', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', 'buffer', 'PASS', FALSE, NULL, NULL, 'Буфер справний'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa16', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01', 'indicator', 'PASS', FALSE, NULL, NULL, 'Індикація працює');

INSERT INTO telemetry_batches (id, tenant_id, post_id, device_sent_at, measurement_count) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01', '11111111-1111-1111-1111-111111111111',
     '55555555-5555-5555-5555-555555555551', now() - interval '5 minutes', 3);

INSERT INTO telemetry_measurements (batch_id, post_id, tenant_id, measured_at, temperature_c, voltage_v, rssi, online) VALUES
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01', '55555555-5555-5555-5555-555555555551', '11111111-1111-1111-1111-111111111111', now() - interval '5 minutes', 24.30, 12.05, -51, TRUE),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01', '55555555-5555-5555-5555-555555555551', '11111111-1111-1111-1111-111111111111', now() - interval '4 minutes', 24.50, 12.08, -53, TRUE),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01', '55555555-5555-5555-5555-555555555551', '11111111-1111-1111-1111-111111111111', now() - interval '3 minutes', 24.60, 12.10, -52, TRUE);

INSERT INTO daily_aggregates (id, post_id, tenant_id, aggregate_date, avg_temp_c, min_temp_c, max_temp_c, avg_voltage_v, min_voltage_v, max_voltage_v, sample_count, downtime_minutes) VALUES
    ('cccccccc-cccc-cccc-cccc-cccccccccc01', '55555555-5555-5555-5555-555555555551', '11111111-1111-1111-1111-111111111111',
     CURRENT_DATE, 24.47, 24.30, 24.60, 12.08, 12.05, 12.10, 3, 0);

INSERT INTO audit_log (tenant_id, user_id, action, entity_type, entity_id, details) VALUES
    ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222', 'CREATE', 'TICKET', '88888888-8888-8888-8888-888888888882', '{"source":"seed"}');
