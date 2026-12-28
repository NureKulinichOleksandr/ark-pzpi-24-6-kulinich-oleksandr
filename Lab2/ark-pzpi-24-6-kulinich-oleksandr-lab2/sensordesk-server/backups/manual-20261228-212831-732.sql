--
-- PostgreSQL database dump
--

\restrict 4QlXeoUPBfS1ayaBrhfAAiMyyW2keHcxPnA23iz7AU0hatrAyQgU8X6006qAv8I

-- Dumped from database version 16.15
-- Dumped by pg_dump version 16.15

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.visits DROP CONSTRAINT IF EXISTS visits_ticket_id_fkey;
ALTER TABLE IF EXISTS ONLY public.visits DROP CONSTRAINT IF EXISTS visits_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.visits DROP CONSTRAINT IF EXISTS visits_technician_id_fkey;
ALTER TABLE IF EXISTS ONLY public.visits DROP CONSTRAINT IF EXISTS visits_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.tickets DROP CONSTRAINT IF EXISTS tickets_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.tickets DROP CONSTRAINT IF EXISTS tickets_site_id_fkey;
ALTER TABLE IF EXISTS ONLY public.tickets DROP CONSTRAINT IF EXISTS tickets_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.tickets DROP CONSTRAINT IF EXISTS tickets_created_by_fkey;
ALTER TABLE IF EXISTS ONLY public.tickets DROP CONSTRAINT IF EXISTS tickets_assignee_id_fkey;
ALTER TABLE IF EXISTS ONLY public.threshold_profiles DROP CONSTRAINT IF EXISTS threshold_profiles_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.telemetry_measurements DROP CONSTRAINT IF EXISTS telemetry_measurements_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.telemetry_measurements DROP CONSTRAINT IF EXISTS telemetry_measurements_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.telemetry_measurements DROP CONSTRAINT IF EXISTS telemetry_measurements_batch_id_fkey;
ALTER TABLE IF EXISTS ONLY public.telemetry_batches DROP CONSTRAINT IF EXISTS telemetry_batches_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.telemetry_batches DROP CONSTRAINT IF EXISTS telemetry_batches_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.sites DROP CONSTRAINT IF EXISTS sites_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.service_windows DROP CONSTRAINT IF EXISTS service_windows_site_id_fkey;
ALTER TABLE IF EXISTS ONLY public.self_tests DROP CONSTRAINT IF EXISTS self_tests_visit_id_fkey;
ALTER TABLE IF EXISTS ONLY public.self_tests DROP CONSTRAINT IF EXISTS self_tests_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.self_tests DROP CONSTRAINT IF EXISTS self_tests_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.self_test_checks DROP CONSTRAINT IF EXISTS self_test_checks_self_test_id_fkey;
ALTER TABLE IF EXISTS ONLY public.posts DROP CONSTRAINT IF EXISTS posts_threshold_profile_id_fkey;
ALTER TABLE IF EXISTS ONLY public.posts DROP CONSTRAINT IF EXISTS posts_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.posts DROP CONSTRAINT IF EXISTS posts_site_id_fkey;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.instructions DROP CONSTRAINT IF EXISTS instructions_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.diagnostic_proposals DROP CONSTRAINT IF EXISTS diagnostic_proposals_ticket_id_fkey;
ALTER TABLE IF EXISTS ONLY public.diagnostic_proposals DROP CONSTRAINT IF EXISTS diagnostic_proposals_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.diagnostic_proposals DROP CONSTRAINT IF EXISTS diagnostic_proposals_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.diagnostic_proposals DROP CONSTRAINT IF EXISTS diagnostic_proposals_decided_by_fkey;
ALTER TABLE IF EXISTS ONLY public.diagnostic_proposals DROP CONSTRAINT IF EXISTS diagnostic_proposals_created_by_fkey;
ALTER TABLE IF EXISTS ONLY public.daily_aggregates DROP CONSTRAINT IF EXISTS daily_aggregates_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.daily_aggregates DROP CONSTRAINT IF EXISTS daily_aggregates_post_id_fkey;
ALTER TABLE IF EXISTS ONLY public.certificates DROP CONSTRAINT IF EXISTS certificates_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.business_settings DROP CONSTRAINT IF EXISTS business_settings_tenant_id_fkey;
ALTER TABLE IF EXISTS ONLY public.audit_log DROP CONSTRAINT IF EXISTS audit_log_user_id_fkey;
ALTER TABLE IF EXISTS ONLY public.audit_log DROP CONSTRAINT IF EXISTS audit_log_tenant_id_fkey;
DROP INDEX IF EXISTS public.uq_tickets_open_post_type;
DROP INDEX IF EXISTS public.idx_notifications_user;
DROP INDEX IF EXISTS public.idx_diagnostic_proposals_ticket;
DROP INDEX IF EXISTS public.idx_certificates_tenant;
DROP INDEX IF EXISTS public.flyway_schema_history_s_idx;
ALTER TABLE IF EXISTS ONLY public.visits DROP CONSTRAINT IF EXISTS visits_pkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_pkey;
ALTER TABLE IF EXISTS ONLY public.users DROP CONSTRAINT IF EXISTS users_email_key;
ALTER TABLE IF EXISTS ONLY public.posts DROP CONSTRAINT IF EXISTS uq_posts_serial;
ALTER TABLE IF EXISTS ONLY public.daily_aggregates DROP CONSTRAINT IF EXISTS uq_aggregates_post_date;
ALTER TABLE IF EXISTS ONLY public.tickets DROP CONSTRAINT IF EXISTS tickets_pkey;
ALTER TABLE IF EXISTS ONLY public.threshold_profiles DROP CONSTRAINT IF EXISTS threshold_profiles_pkey;
ALTER TABLE IF EXISTS ONLY public.tenants DROP CONSTRAINT IF EXISTS tenants_pkey;
ALTER TABLE IF EXISTS ONLY public.tenants DROP CONSTRAINT IF EXISTS tenants_code_key;
ALTER TABLE IF EXISTS ONLY public.telemetry_measurements DROP CONSTRAINT IF EXISTS telemetry_measurements_pkey;
ALTER TABLE IF EXISTS ONLY public.telemetry_batches DROP CONSTRAINT IF EXISTS telemetry_batches_pkey;
ALTER TABLE IF EXISTS ONLY public.sites DROP CONSTRAINT IF EXISTS sites_pkey;
ALTER TABLE IF EXISTS ONLY public.service_windows DROP CONSTRAINT IF EXISTS service_windows_pkey;
ALTER TABLE IF EXISTS ONLY public.self_tests DROP CONSTRAINT IF EXISTS self_tests_pkey;
ALTER TABLE IF EXISTS ONLY public.self_test_checks DROP CONSTRAINT IF EXISTS self_test_checks_pkey;
ALTER TABLE IF EXISTS ONLY public.posts DROP CONSTRAINT IF EXISTS posts_pkey;
ALTER TABLE IF EXISTS ONLY public.notifications DROP CONSTRAINT IF EXISTS notifications_pkey;
ALTER TABLE IF EXISTS ONLY public.instructions DROP CONSTRAINT IF EXISTS instructions_post_id_key;
ALTER TABLE IF EXISTS ONLY public.instructions DROP CONSTRAINT IF EXISTS instructions_pkey;
ALTER TABLE IF EXISTS ONLY public.flyway_schema_history DROP CONSTRAINT IF EXISTS flyway_schema_history_pk;
ALTER TABLE IF EXISTS ONLY public.diagnostic_proposals DROP CONSTRAINT IF EXISTS diagnostic_proposals_pkey;
ALTER TABLE IF EXISTS ONLY public.daily_aggregates DROP CONSTRAINT IF EXISTS daily_aggregates_pkey;
ALTER TABLE IF EXISTS ONLY public.certificates DROP CONSTRAINT IF EXISTS certificates_pkey;
ALTER TABLE IF EXISTS ONLY public.business_settings DROP CONSTRAINT IF EXISTS business_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.audit_log DROP CONSTRAINT IF EXISTS audit_log_pkey;
DROP TABLE IF EXISTS public.visits;
DROP TABLE IF EXISTS public.users;
DROP TABLE IF EXISTS public.tickets;
DROP TABLE IF EXISTS public.threshold_profiles;
DROP TABLE IF EXISTS public.tenants;
DROP TABLE IF EXISTS public.telemetry_measurements;
DROP TABLE IF EXISTS public.telemetry_batches;
DROP TABLE IF EXISTS public.sites;
DROP TABLE IF EXISTS public.service_windows;
DROP TABLE IF EXISTS public.self_tests;
DROP TABLE IF EXISTS public.self_test_checks;
DROP TABLE IF EXISTS public.posts;
DROP TABLE IF EXISTS public.notifications;
DROP TABLE IF EXISTS public.instructions;
DROP TABLE IF EXISTS public.flyway_schema_history;
DROP TABLE IF EXISTS public.diagnostic_proposals;
DROP TABLE IF EXISTS public.daily_aggregates;
DROP TABLE IF EXISTS public.certificates;
DROP TABLE IF EXISTS public.business_settings;
DROP TABLE IF EXISTS public.audit_log;
SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: audit_log; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.audit_log (
    id bigint NOT NULL,
    tenant_id uuid,
    user_id uuid,
    action character varying(50) NOT NULL,
    entity_type character varying(50),
    entity_id uuid,
    details jsonb,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: audit_log_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.audit_log ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.audit_log_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: business_settings; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.business_settings (
    tenant_id uuid NOT NULL,
    settings jsonb NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: certificates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.certificates (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    name character varying(150) NOT NULL,
    type character varying(20) NOT NULL,
    subject character varying(300),
    fingerprint character varying(128),
    valid_from timestamp with time zone,
    valid_to timestamp with time zone,
    active boolean DEFAULT true NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_certificates_type CHECK (((type)::text = ANY ((ARRAY['TLS'::character varying, 'DEVICE'::character varying, 'JWT'::character varying])::text[])))
);


--
-- Name: daily_aggregates; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.daily_aggregates (
    id uuid NOT NULL,
    post_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    aggregate_date date NOT NULL,
    avg_temp_c numeric(6,2),
    min_temp_c numeric(6,2),
    max_temp_c numeric(6,2),
    avg_voltage_v numeric(6,2),
    min_voltage_v numeric(6,2),
    max_voltage_v numeric(6,2),
    sample_count integer DEFAULT 0 NOT NULL,
    downtime_minutes integer DEFAULT 0 NOT NULL
);


--
-- Name: diagnostic_proposals; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.diagnostic_proposals (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    post_id uuid NOT NULL,
    instruction_version integer,
    content text NOT NULL,
    references_json jsonb,
    status character varying(20) DEFAULT 'PROPOSED'::character varying NOT NULL,
    created_by uuid,
    decided_by uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    decided_at timestamp with time zone,
    CONSTRAINT chk_diagnostic_proposals_status CHECK (((status)::text = ANY ((ARRAY['PROPOSED'::character varying, 'APPROVED'::character varying, 'REJECTED'::character varying])::text[])))
);


--
-- Name: flyway_schema_history; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.flyway_schema_history (
    installed_rank integer NOT NULL,
    version character varying(50),
    description character varying(200) NOT NULL,
    type character varying(20) NOT NULL,
    script character varying(1000) NOT NULL,
    checksum integer,
    installed_by character varying(100) NOT NULL,
    installed_on timestamp without time zone DEFAULT now() NOT NULL,
    execution_time integer NOT NULL,
    success boolean NOT NULL
);


--
-- Name: instructions; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.instructions (
    id uuid NOT NULL,
    post_id uuid NOT NULL,
    content text NOT NULL,
    version integer DEFAULT 1 NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: notifications; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.notifications (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    user_id uuid NOT NULL,
    type character varying(30) NOT NULL,
    title character varying(300) NOT NULL,
    message text,
    entity_type character varying(50),
    entity_id uuid,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    read_at timestamp with time zone
);


--
-- Name: posts; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.posts (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    site_id uuid NOT NULL,
    threshold_profile_id uuid,
    name character varying(200) NOT NULL,
    serial_number character varying(100) NOT NULL,
    model character varying(100),
    device_key_hash character varying(64) NOT NULL,
    status character varying(20) DEFAULT 'ACTIVE'::character varying NOT NULL,
    firmware_version character varying(50),
    installed_at timestamp with time zone,
    last_seen_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_posts_status CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'MAINTENANCE'::character varying, 'RETIRED'::character varying])::text[])))
);


--
-- Name: self_test_checks; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.self_test_checks (
    id uuid NOT NULL,
    self_test_id uuid NOT NULL,
    name character varying(50) NOT NULL,
    result character varying(10) NOT NULL,
    critical boolean DEFAULT false NOT NULL,
    measured_value numeric(12,4),
    threshold_value numeric(12,4),
    details character varying(500),
    CONSTRAINT chk_checks_result CHECK (((result)::text = ANY ((ARRAY['PASS'::character varying, 'WARN'::character varying, 'FAIL'::character varying])::text[])))
);


--
-- Name: self_tests; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.self_tests (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    post_id uuid NOT NULL,
    visit_id uuid,
    trigger_source character varying(20) NOT NULL,
    verdict character varying(10) NOT NULL,
    started_at timestamp with time zone NOT NULL,
    finished_at timestamp with time zone NOT NULL,
    received_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_self_tests_trigger CHECK (((trigger_source)::text = ANY ((ARRAY['BUTTON'::character varying, 'BLE'::character varying, 'SERVER'::character varying])::text[]))),
    CONSTRAINT chk_self_tests_verdict CHECK (((verdict)::text = ANY ((ARRAY['PASS'::character varying, 'WARN'::character varying, 'FAIL'::character varying])::text[])))
);


--
-- Name: service_windows; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.service_windows (
    id uuid NOT NULL,
    site_id uuid NOT NULL,
    day_of_week smallint NOT NULL,
    start_time time without time zone NOT NULL,
    end_time time without time zone NOT NULL,
    valid_from date,
    valid_to date,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_windows_dow CHECK (((day_of_week >= 1) AND (day_of_week <= 7))),
    CONSTRAINT chk_windows_time CHECK ((start_time < end_time))
);


--
-- Name: sites; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.sites (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    name character varying(200) NOT NULL,
    address character varying(300),
    criticality character varying(20) DEFAULT 'MEDIUM'::character varying NOT NULL,
    time_zone character varying(50) DEFAULT 'Europe/Kyiv'::character varying NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_sites_criticality CHECK (((criticality)::text = ANY ((ARRAY['LOW'::character varying, 'MEDIUM'::character varying, 'HIGH'::character varying, 'CRITICAL'::character varying])::text[])))
);


--
-- Name: telemetry_batches; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.telemetry_batches (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    post_id uuid NOT NULL,
    device_sent_at timestamp with time zone,
    received_at timestamp with time zone DEFAULT now() NOT NULL,
    measurement_count integer NOT NULL
);


--
-- Name: telemetry_measurements; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.telemetry_measurements (
    id bigint NOT NULL,
    batch_id uuid NOT NULL,
    post_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    measured_at timestamp with time zone NOT NULL,
    temperature_c numeric(6,2),
    voltage_v numeric(6,2),
    rssi integer,
    online boolean DEFAULT true NOT NULL
);


--
-- Name: telemetry_measurements_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.telemetry_measurements ALTER COLUMN id ADD GENERATED ALWAYS AS IDENTITY (
    SEQUENCE NAME public.telemetry_measurements_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: tenants; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.tenants (
    id uuid NOT NULL,
    code character varying(50) NOT NULL,
    name character varying(200) NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL
);


--
-- Name: threshold_profiles; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.threshold_profiles (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    name character varying(100) NOT NULL,
    temp_min_c numeric(6,2) NOT NULL,
    temp_max_c numeric(6,2) NOT NULL,
    voltage_min_v numeric(6,2) NOT NULL,
    offline_minutes integer NOT NULL,
    stable_minutes integer NOT NULL,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_thresholds_offline CHECK ((offline_minutes > 0)),
    CONSTRAINT chk_thresholds_stable CHECK ((stable_minutes > 0)),
    CONSTRAINT chk_thresholds_temp CHECK ((temp_min_c < temp_max_c))
);


--
-- Name: tickets; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.tickets (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    post_id uuid NOT NULL,
    site_id uuid NOT NULL,
    type character varying(30) NOT NULL,
    status character varying(30) DEFAULT 'NEW'::character varying NOT NULL,
    priority character varying(20) DEFAULT 'MEDIUM'::character varying NOT NULL,
    title character varying(300) NOT NULL,
    description text,
    created_by uuid,
    assignee_id uuid,
    target_response_minutes integer,
    due_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    closed_at timestamp with time zone,
    first_response_at timestamp with time zone,
    CONSTRAINT chk_tickets_priority CHECK (((priority)::text = ANY ((ARRAY['LOW'::character varying, 'MEDIUM'::character varying, 'HIGH'::character varying, 'CRITICAL'::character varying])::text[]))),
    CONSTRAINT chk_tickets_status CHECK (((status)::text = ANY ((ARRAY['NEW'::character varying, 'ASSIGNED'::character varying, 'SCHEDULED'::character varying, 'IN_PROGRESS'::character varying, 'AWAITING_VERIFICATION'::character varying, 'DONE'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT chk_tickets_type CHECK (((type)::text = ANY ((ARRAY['OFFLINE'::character varying, 'OVERHEAT'::character varying, 'UNDERVOLTAGE'::character varying, 'MANUAL'::character varying])::text[])))
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    email character varying(255) NOT NULL,
    password_hash character varying(255) NOT NULL,
    full_name character varying(200) NOT NULL,
    role character varying(20) NOT NULL,
    locale character varying(10) DEFAULT 'uk'::character varying NOT NULL,
    time_zone character varying(50) DEFAULT 'Europe/Kyiv'::character varying NOT NULL,
    unit_system character varying(10) DEFAULT 'METRIC'::character varying NOT NULL,
    enabled boolean DEFAULT true NOT NULL,
    consent_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    CONSTRAINT chk_users_role CHECK (((role)::text = ANY ((ARRAY['ADMIN'::character varying, 'DISPATCHER'::character varying, 'TECHNICIAN'::character varying, 'CUSTOMER'::character varying])::text[]))),
    CONSTRAINT chk_users_units CHECK (((unit_system)::text = ANY ((ARRAY['METRIC'::character varying, 'IMPERIAL'::character varying])::text[])))
);


--
-- Name: visits; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.visits (
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    ticket_id uuid NOT NULL,
    post_id uuid NOT NULL,
    technician_id uuid NOT NULL,
    status character varying(20) DEFAULT 'PLANNED'::character varying NOT NULL,
    scheduled_start timestamp with time zone,
    scheduled_end timestamp with time zone,
    started_at timestamp with time zone,
    completed_at timestamp with time zone,
    notes text,
    created_at timestamp with time zone DEFAULT now() NOT NULL,
    updated_at timestamp with time zone DEFAULT now() NOT NULL,
    photo_url character varying(500),
    CONSTRAINT chk_visits_status CHECK (((status)::text = ANY ((ARRAY['PLANNED'::character varying, 'IN_PROGRESS'::character varying, 'COMPLETED'::character varying, 'CANCELLED'::character varying])::text[])))
);


--
-- Data for Name: audit_log; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.audit_log (id, tenant_id, user_id, action, entity_type, entity_id, details, created_at) FROM stdin;
1	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	CREATE	TICKET	88888888-8888-8888-8888-888888888882	{"source": "seed"}	2026-12-28 14:19:31.626106+00
2	\N	\N	LOGIN	USER	22222222-2222-2222-2222-222222222222	\N	2026-12-28 14:19:59.425937+00
3	11111111-1111-1111-1111-111111111111	\N	INGEST	TELEMETRY_BATCH	442eb435-c9e3-407d-af54-efc7aa73f78a	\N	2026-12-28 14:20:48.359028+00
4	11111111-1111-1111-1111-111111111111	\N	CREATE	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"type": "OVERHEAT", "source": "rules"}	2026-12-28 14:20:48.385445+00
5	11111111-1111-1111-1111-111111111111	\N	INGEST	TELEMETRY_BATCH	20bedee1-15af-4393-9e4b-251a56a33e35	\N	2026-12-28 14:22:41.398738+00
6	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	ASSIGN	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	\N	2026-12-28 14:25:56.305645+00
7	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "SCHEDULED"}	2026-12-28 14:26:41.019728+00
8	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "IN_PROGRESS"}	2026-12-28 14:26:48.929834+00
9	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "AWAITING_VERIFICATION"}	2026-12-28 14:26:54.889195+00
10	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "IN_PROGRESS", "reason": "verification_failed", "reasons": "verify.visitMissing,verify.telemetryNotCovered,verify.telemetryUnstable"}	2026-12-28 14:27:01.357888+00
11	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	CREATE	VISIT	1b1fb088-6e5b-47cd-82a2-2cb528a19055	\N	2026-12-28 14:28:33.091711+00
12	11111111-1111-1111-1111-111111111111	\N	CREATE	TICKET	222e764a-8f69-4f69-8434-f25405c96cfd	{"type": "OFFLINE", "source": "rules"}	2026-12-28 14:28:34.52839+00
13	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	START	VISIT	1b1fb088-6e5b-47cd-82a2-2cb528a19055	\N	2026-12-28 14:28:52.857798+00
14	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	COMPLETE	VISIT	1b1fb088-6e5b-47cd-82a2-2cb528a19055	\N	2026-12-28 14:29:13.800965+00
15	11111111-1111-1111-1111-111111111111	\N	INGEST	SELF_TEST	59a50833-e111-4d5b-82c9-bd809148c228	\N	2026-12-28 14:31:06.36796+00
16	11111111-1111-1111-1111-111111111111	\N	INGEST	TELEMETRY_BATCH	e7fb795b-c42e-4a31-bf4d-2481d9f27775	\N	2026-12-28 14:31:38.938798+00
17	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "AWAITING_VERIFICATION"}	2026-12-28 14:32:28.561966+00
18	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "IN_PROGRESS", "reason": "verification_failed", "reasons": "verify.telemetryNotCovered,verify.telemetryUnstable"}	2026-12-28 14:32:33.644407+00
19	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "AWAITING_VERIFICATION"}	2026-12-28 14:33:33.233451+00
20	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "IN_PROGRESS", "reason": "verification_failed", "reasons": "verify.telemetryNotCovered"}	2026-12-28 14:33:36.096088+00
21	11111111-1111-1111-1111-111111111111	\N	INGEST	SELF_TEST	b78eeb8b-3018-4b12-b36e-4020ce71fd05	\N	2026-12-28 14:33:57.451134+00
22	11111111-1111-1111-1111-111111111111	\N	INGEST	TELEMETRY_BATCH	bd12726f-d486-4789-9697-5b79963790e7	\N	2026-12-28 14:34:07.921129+00
23	\N	\N	LOGIN	USER	22222222-2222-2222-2222-222222222222	\N	2026-12-28 14:35:26.435987+00
24	11111111-1111-1111-1111-111111111111	\N	INGEST	SELF_TEST	7d2fd4c5-1dc3-4a3c-a233-1b105d9cc074	\N	2026-12-28 14:36:19.12164+00
25	11111111-1111-1111-1111-111111111111	\N	INGEST	TELEMETRY_BATCH	9f68e174-3a50-495d-9841-bb239b76d10b	\N	2026-12-28 14:36:39.845253+00
26	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "AWAITING_VERIFICATION"}	2026-12-28 14:37:08.862533+00
27	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	STATUS	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	{"to": "DONE"}	2026-12-28 14:37:19.102596+00
28	\N	\N	LOGIN	USER	22222222-2222-2222-2222-222222222221	\N	2026-12-28 21:14:12.614164+00
29	\N	\N	LOGIN	USER	22222222-2222-2222-2222-222222222221	\N	2026-12-28 21:28:31.664777+00
\.


--
-- Data for Name: business_settings; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.business_settings (tenant_id, settings, updated_at) FROM stdin;
\.


--
-- Data for Name: certificates; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.certificates (id, tenant_id, name, type, subject, fingerprint, valid_from, valid_to, active, created_at) FROM stdin;
\.


--
-- Data for Name: daily_aggregates; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.daily_aggregates (id, post_id, tenant_id, aggregate_date, avg_temp_c, min_temp_c, max_temp_c, avg_voltage_v, min_voltage_v, max_voltage_v, sample_count, downtime_minutes) FROM stdin;
cccccccc-cccc-cccc-cccc-cccccccccc01	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28	24.47	24.30	24.60	12.08	12.05	12.10	3	0
\.


--
-- Data for Name: diagnostic_proposals; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.diagnostic_proposals (id, tenant_id, ticket_id, post_id, instruction_version, content, references_json, status, created_by, decided_by, created_at, decided_at) FROM stdin;
\.


--
-- Data for Name: flyway_schema_history; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.flyway_schema_history (installed_rank, version, description, type, script, checksum, installed_by, installed_on, execution_time, success) FROM stdin;
1	1	schema	SQL	V1__schema.sql	1932559356	sensordesk	2026-12-28 16:19:31.476031	112	t
2	2	seed	SQL	V2__seed.sql	1050453797	sensordesk	2026-12-28 16:19:31.619319	12	t
3	3	recovery verification	SQL	V3__recovery_verification.sql	1476078692	sensordesk	2026-12-28 16:19:31.646349	1	t
4	4	sla tracking	SQL	V4__sla_tracking.sql	-1767917327	sensordesk	2026-12-28 16:19:31.657151	2	t
5	5	business settings	SQL	V5__business_settings.sql	502830982	sensordesk	2026-12-28 16:19:31.675628	11	t
6	6	diagnostics notifications certificates	SQL	V6__diagnostics_notifications_certificates.sql	-977736690	sensordesk	2026-12-28 16:19:31.695349	32	t
\.


--
-- Data for Name: instructions; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.instructions (id, post_id, content, version, updated_at) FROM stdin;
66666666-6666-6666-6666-666666666661	55555555-5555-5555-5555-555555555551	Інструкція поста SD-001. 1) Перевірити живлення 12 В. 2) Оглянути датчик температури. 3) Перезавантажити вузол. 4) Запустити самотест.	1	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: notifications; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.notifications (id, tenant_id, user_id, type, title, message, entity_type, entity_id, created_at, read_at) FROM stdin;
1e209918-3eec-4cd2-8bf6-e3832d573c9d	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	TICKET_CREATED	Автоматична заявка: Перегрів поста SD-001	Пост SD-001: температура 55.0 °C вище порогу 40.00 °C	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	2026-12-28 14:20:48.391327+00	\N
c97883fc-7250-4a3a-ab19-0f43ac9bdbc9	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222221	TICKET_CREATED	Автоматична заявка: Перегрів поста SD-001	Пост SD-001: температура 55.0 °C вище порогу 40.00 °C	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	2026-12-28 14:20:48.394407+00	\N
77565625-2eec-4cd4-9e66-ef2787c2ba29	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222223	TICKET_ASSIGNED	Вас призначено на заявку: Перегрів поста SD-001	Пост SD-001: температура 70.0 °C вище порогу 40.00 °C	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	2026-12-28 14:25:56.308803+00	\N
63e16a15-6bd4-4adc-8f9c-f4ee4aa33f87	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222223	VERIFICATION_FAILED	Перевірка відновлення не пройдена: Перегрів поста SD-001	verify.visitMissing, verify.telemetryNotCovered, verify.telemetryUnstable	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	2026-12-28 14:27:01.35896+00	\N
006c9177-ce98-4617-9568-daaa293ce2f6	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222222	TICKET_CREATED	Автоматична заявка: Пост SD-001 недоступний	Пост SD-001: немає телеметрії з 2026-12-28T14:22:41.396206Z (порог 5 хв)	TICKET	222e764a-8f69-4f69-8434-f25405c96cfd	2026-12-28 14:28:34.531677+00	\N
43c5b3b0-51a7-4093-aef3-c91155e209a8	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222221	TICKET_CREATED	Автоматична заявка: Пост SD-001 недоступний	Пост SD-001: немає телеметрії з 2026-12-28T14:22:41.396206Z (порог 5 хв)	TICKET	222e764a-8f69-4f69-8434-f25405c96cfd	2026-12-28 14:28:34.534352+00	\N
9a2d88b3-9198-4181-9e2b-373fb05675fd	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222223	VERIFICATION_FAILED	Перевірка відновлення не пройдена: Перегрів поста SD-001	verify.telemetryNotCovered, verify.telemetryUnstable	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	2026-12-28 14:32:33.645228+00	\N
6a5f5587-63af-410d-95d4-c4046a6f0c27	11111111-1111-1111-1111-111111111111	22222222-2222-2222-2222-222222222223	VERIFICATION_FAILED	Перевірка відновлення не пройдена: Перегрів поста SD-001	verify.telemetryNotCovered	TICKET	b16b9048-21a6-48f0-9bba-8dadb2bbed31	2026-12-28 14:33:36.09693+00	\N
\.


--
-- Data for Name: posts; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.posts (id, tenant_id, site_id, threshold_profile_id, name, serial_number, model, device_key_hash, status, firmware_version, installed_at, last_seen_at, created_at, updated_at) FROM stdin;
55555555-5555-5555-5555-555555555552	11111111-1111-1111-1111-111111111111	33333333-3333-3333-3333-333333333331	44444444-4444-4444-4444-444444444441	Пост живлення ЦОД-1/Б	SD-002	ESP32-S3	8526b5ea06df95c1ae3ad5d187bc037321068063fe97763849e1556530f9c2a3	ACTIVE	1.0.0	2026-11-28 14:19:31.626106+00	2026-12-28 14:17:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
55555555-5555-5555-5555-555555555553	11111111-1111-1111-1111-111111111111	33333333-3333-3333-3333-333333333331	44444444-4444-4444-4444-444444444441	Пост температури ЦОД-1/В	SD-003	ESP32-S3	907b6d1224358938aacfde8e2590be4d626cda9000470f35c10d346085978236	MAINTENANCE	1.0.0	2026-12-08 14:19:31.626106+00	2026-12-28 13:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	33333333-3333-3333-3333-333333333331	44444444-4444-4444-4444-444444444441	Пост температури ЦОД-1/А	SD-001	ESP32-S3	048e5049c5f92ca53beeb028ffa0b326552a5141c920395ff7e3c8664c412413	ACTIVE	1.0.0	2026-11-28 14:19:31.626106+00	2026-12-28 14:36:39.840007+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: self_test_checks; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.self_test_checks (id, self_test_id, name, result, critical, measured_value, threshold_value, details) FROM stdin;
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa11	aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	identity	PASS	t	\N	\N	Ідентифікатор і час коректні
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa12	aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	temperature	PASS	t	24.5000	40.0000	Температура в нормі
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa13	aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	voltage	PASS	t	12.1000	11.5000	Напруга в нормі
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa14	aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	connectivity	PASS	f	-52.0000	-80.0000	RSSI достатній
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa15	aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	buffer	PASS	f	\N	\N	Буфер справний
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa16	aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	indicator	PASS	f	\N	\N	Індикація працює
0ef3a865-293d-4f8e-9d7c-61accc38fbaf	59a50833-e111-4d5b-82c9-bd809148c228	identity	PASS	t	\N	\N	Ідентифікатор і час коректні
8507e9c6-b560-4368-bff5-53aa89a11a11	59a50833-e111-4d5b-82c9-bd809148c228	temperature	PASS	t	25.0000	40.0000	Температура в нормі
ca74dd95-b135-43d7-90c0-8f177fee7883	59a50833-e111-4d5b-82c9-bd809148c228	voltage	PASS	t	12.1000	11.5000	Напруга в нормі
64b0854a-3f09-468e-a898-8f3722f1d33d	b78eeb8b-3018-4b12-b36e-4020ce71fd05	identity	PASS	t	\N	\N	Ідентифікатор і час коректні
1f876eec-ad1b-4cfe-9e2c-9af379f8138b	b78eeb8b-3018-4b12-b36e-4020ce71fd05	temperature	PASS	t	25.0000	40.0000	Температура в нормі
e70e8ded-7f55-45c7-bc2c-0d24f86ecbf1	b78eeb8b-3018-4b12-b36e-4020ce71fd05	voltage	PASS	t	12.1000	11.5000	Напруга в нормі
b987eb0a-c477-4e9f-970e-58d917ed4afd	7d2fd4c5-1dc3-4a3c-a233-1b105d9cc074	identity	PASS	t	\N	\N	Ідентифікатор і час коректні
70528254-e04e-491b-a285-4c815390ec37	7d2fd4c5-1dc3-4a3c-a233-1b105d9cc074	temperature	PASS	t	25.0000	40.0000	Температура в нормі
ba296671-e71a-4674-93dc-36fb155b5692	7d2fd4c5-1dc3-4a3c-a233-1b105d9cc074	voltage	PASS	t	12.1000	11.5000	Напруга в нормі
\.


--
-- Data for Name: self_tests; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.self_tests (id, tenant_id, post_id, visit_id, trigger_source, verdict, started_at, finished_at, received_at) FROM stdin;
aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaa01	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	\N	BUTTON	PASS	2026-12-28 14:09:31.626106+00	2026-12-28 14:10:31.626106+00	2026-12-28 14:19:31.626106+00
59a50833-e111-4d5b-82c9-bd809148c228	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	1b1fb088-6e5b-47cd-82a2-2cb528a19055	BUTTON	PASS	2026-12-28 14:30:58+00	2026-12-28 14:30:58+00	2026-12-28 14:31:06.346096+00
b78eeb8b-3018-4b12-b36e-4020ce71fd05	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	1b1fb088-6e5b-47cd-82a2-2cb528a19055	BUTTON	PASS	2026-12-28 14:33:52+00	2026-12-28 14:33:52+00	2026-12-28 14:33:57.447881+00
7d2fd4c5-1dc3-4a3c-a233-1b105d9cc074	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	1b1fb088-6e5b-47cd-82a2-2cb528a19055	BUTTON	PASS	2026-12-28 14:36:02+00	2026-12-28 14:36:02+00	2026-12-28 14:36:19.11899+00
\.


--
-- Data for Name: service_windows; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.service_windows (id, site_id, day_of_week, start_time, end_time, valid_from, valid_to, created_at) FROM stdin;
77777777-7777-7777-7777-777777777771	33333333-3333-3333-3333-333333333331	1	09:00:00	18:00:00	\N	\N	2026-12-28 14:19:31.626106+00
77777777-7777-7777-7777-777777777772	33333333-3333-3333-3333-333333333331	3	09:00:00	18:00:00	\N	\N	2026-12-28 14:19:31.626106+00
77777777-7777-7777-7777-777777777773	33333333-3333-3333-3333-333333333331	5	09:00:00	18:00:00	\N	\N	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: sites; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.sites (id, tenant_id, name, address, criticality, time_zone, created_at, updated_at) FROM stdin;
33333333-3333-3333-3333-333333333331	11111111-1111-1111-1111-111111111111	Серверне приміщення ЦОД-1	м. Харків, вул. Науки, 14	CRITICAL	Europe/Kyiv	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
33333333-3333-3333-3333-333333333332	11111111-1111-1111-1111-111111111112	Склад іншого замовника	м. Київ, вул. Польова, 2	LOW	Europe/Kyiv	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: telemetry_batches; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.telemetry_batches (id, tenant_id, post_id, device_sent_at, received_at, measurement_count) FROM stdin;
bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	2026-12-28 14:14:31.626106+00	2026-12-28 14:19:31.626106+00	3
442eb435-c9e3-407d-af54-efc7aa73f78a	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	2026-12-28 14:20:32+00	2026-12-28 14:20:48.35158+00	1
20bedee1-15af-4393-9e4b-251a56a33e35	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	2026-12-28 14:22:34+00	2026-12-28 14:22:41.396206+00	1
e7fb795b-c42e-4a31-bf4d-2481d9f27775	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	2026-12-28 14:31:25+00	2026-12-28 14:31:38.932017+00	3
bd12726f-d486-4789-9697-5b79963790e7	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	2026-12-28 14:34:02+00	2026-12-28 14:34:07.916724+00	3
9f68e174-3a50-495d-9841-bb239b76d10b	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	2026-12-28 14:36:29+00	2026-12-28 14:36:39.840007+00	3
\.


--
-- Data for Name: telemetry_measurements; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.telemetry_measurements (id, batch_id, post_id, tenant_id, measured_at, temperature_c, voltage_v, rssi, online) FROM stdin;
1	bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:14:31.626106+00	24.30	12.05	-51	t
2	bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:15:31.626106+00	24.50	12.08	-53	t
3	bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbb01	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:16:31.626106+00	24.60	12.10	-52	t
4	442eb435-c9e3-407d-af54-efc7aa73f78a	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:20:32+00	55.00	12.10	-50	t
5	20bedee1-15af-4393-9e4b-251a56a33e35	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:22:34+00	70.00	12.10	-50	t
6	e7fb795b-c42e-4a31-bf4d-2481d9f27775	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:22:25+00	25.00	12.10	-50	t
7	e7fb795b-c42e-4a31-bf4d-2481d9f27775	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:27:55+00	25.20	12.10	-50	t
8	e7fb795b-c42e-4a31-bf4d-2481d9f27775	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:31:25+00	25.40	12.10	-50	t
9	bd12726f-d486-4789-9697-5b79963790e7	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:25:02+00	25.00	12.10	-50	t
10	bd12726f-d486-4789-9697-5b79963790e7	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:30:32+00	25.20	12.10	-50	t
11	bd12726f-d486-4789-9697-5b79963790e7	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:34:02+00	25.40	12.10	-50	t
12	9f68e174-3a50-495d-9841-bb239b76d10b	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:27:29+00	25.00	12.10	-50	t
13	9f68e174-3a50-495d-9841-bb239b76d10b	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:32:59+00	25.20	12.10	-50	t
14	9f68e174-3a50-495d-9841-bb239b76d10b	55555555-5555-5555-5555-555555555551	11111111-1111-1111-1111-111111111111	2026-12-28 14:36:29+00	25.40	12.10	-50	t
\.


--
-- Data for Name: tenants; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.tenants (id, code, name, created_at) FROM stdin;
11111111-1111-1111-1111-111111111111	demo	Демо-замовник SensorDesk	2026-12-28 14:19:31.626106+00
11111111-1111-1111-1111-111111111112	other	Інший замовник (ізоляція даних)	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: threshold_profiles; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.threshold_profiles (id, tenant_id, name, temp_min_c, temp_max_c, voltage_min_v, offline_minutes, stable_minutes, created_at, updated_at) FROM stdin;
44444444-4444-4444-4444-444444444441	11111111-1111-1111-1111-111111111111	Стандартний профіль	5.00	40.00	11.50	5	10	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: tickets; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.tickets (id, tenant_id, post_id, site_id, type, status, priority, title, description, created_by, assignee_id, target_response_minutes, due_at, created_at, updated_at, closed_at, first_response_at) FROM stdin;
88888888-8888-8888-8888-888888888881	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555553	33333333-3333-3333-3333-333333333331	MANUAL	NEW	MEDIUM	Планове обслуговування поста SD-003	Планова заміна елемента живлення.	22222222-2222-2222-2222-222222222222	\N	240	2026-12-28 18:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	\N	\N
88888888-8888-8888-8888-888888888882	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555552	33333333-3333-3333-3333-333333333331	OFFLINE	ASSIGNED	HIGH	Пост SD-002 недоступний	Пост SD-002: немає телеметрії з 2026-12-28T14:17:31.626106Z (порог 5 хв)	22222222-2222-2222-2222-222222222222	22222222-2222-2222-2222-222222222223	60	2026-12-28 15:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:22:34.455983+00	\N	2026-12-28 14:19:31.626106+00
b16b9048-21a6-48f0-9bba-8dadb2bbed31	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	33333333-3333-3333-3333-333333333331	OVERHEAT	DONE	CRITICAL	Перегрів поста SD-001	Пост SD-001: температура 70.0 °C вище порогу 40.00 °C	\N	22222222-2222-2222-2222-222222222223	15	2026-12-28 14:35:48.370818+00	2026-12-28 14:20:48.370818+00	2026-12-28 14:37:19.10226+00	2026-12-28 14:37:19.102261+00	2026-12-28 14:25:56.305201+00
222e764a-8f69-4f69-8434-f25405c96cfd	11111111-1111-1111-1111-111111111111	55555555-5555-5555-5555-555555555551	33333333-3333-3333-3333-333333333331	OFFLINE	NEW	CRITICAL	Пост SD-001 недоступний	Пост SD-001: немає телеметрії з 2026-12-28T14:36:39.840007Z (порог 5 хв)	\N	\N	15	2026-12-28 14:43:34.513941+00	2026-12-28 14:28:34.513941+00	2026-12-28 21:15:08.77879+00	\N	\N
\.


--
-- Data for Name: users; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.users (id, tenant_id, email, password_hash, full_name, role, locale, time_zone, unit_system, enabled, consent_at, created_at, updated_at) FROM stdin;
22222222-2222-2222-2222-222222222221	11111111-1111-1111-1111-111111111111	admin@sensordesk.local	$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2	Олександр Адміністратор	ADMIN	uk	Europe/Kyiv	METRIC	t	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
22222222-2222-2222-2222-222222222222	11111111-1111-1111-1111-111111111111	dispatcher@sensordesk.local	$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2	Дарина Диспетчер	DISPATCHER	uk	Europe/Kyiv	METRIC	t	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
22222222-2222-2222-2222-222222222223	11111111-1111-1111-1111-111111111111	technician@sensordesk.local	$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2	Тарас Технік	TECHNICIAN	uk	Europe/Kyiv	METRIC	t	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
22222222-2222-2222-2222-222222222224	11111111-1111-1111-1111-111111111111	customer@sensordesk.local	$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2	Катерина Замовник	CUSTOMER	uk	Europe/Kyiv	METRIC	t	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
22222222-2222-2222-2222-222222222225	11111111-1111-1111-1111-111111111112	other@sensordesk.local	$2b$10$xz/aI6.3diEG8C9NiRIqCeqN0dqDsDopIOHD4zzt.WSQjFAI4UkO2	Іван Інший	ADMIN	uk	Europe/Kyiv	METRIC	t	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00
\.


--
-- Data for Name: visits; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.visits (id, tenant_id, ticket_id, post_id, technician_id, status, scheduled_start, scheduled_end, started_at, completed_at, notes, created_at, updated_at, photo_url) FROM stdin;
99999999-9999-9999-9999-999999999991	11111111-1111-1111-1111-111111111111	88888888-8888-8888-8888-888888888882	55555555-5555-5555-5555-555555555552	22222222-2222-2222-2222-222222222223	PLANNED	2026-12-28 16:19:31.626106+00	2026-12-28 17:19:31.626106+00	\N	\N	\N	2026-12-28 14:19:31.626106+00	2026-12-28 14:19:31.626106+00	\N
1b1fb088-6e5b-47cd-82a2-2cb528a19055	11111111-1111-1111-1111-111111111111	b16b9048-21a6-48f0-9bba-8dadb2bbed31	55555555-5555-5555-5555-555555555551	22222222-2222-2222-2222-222222222223	COMPLETED	\N	\N	2026-12-28 14:28:52.857506+00	2026-12-28 14:29:13.800719+00	\N	2026-12-28 14:28:33.089041+00	2026-12-28 14:29:13.800722+00	https://example.com/photo-sd-001.jpg
\.


--
-- Name: audit_log_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.audit_log_id_seq', 29, true);


--
-- Name: telemetry_measurements_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.telemetry_measurements_id_seq', 14, true);


--
-- Name: audit_log audit_log_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_log
    ADD CONSTRAINT audit_log_pkey PRIMARY KEY (id);


--
-- Name: business_settings business_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.business_settings
    ADD CONSTRAINT business_settings_pkey PRIMARY KEY (tenant_id);


--
-- Name: certificates certificates_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.certificates
    ADD CONSTRAINT certificates_pkey PRIMARY KEY (id);


--
-- Name: daily_aggregates daily_aggregates_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.daily_aggregates
    ADD CONSTRAINT daily_aggregates_pkey PRIMARY KEY (id);


--
-- Name: diagnostic_proposals diagnostic_proposals_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnostic_proposals
    ADD CONSTRAINT diagnostic_proposals_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history flyway_schema_history_pk; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.flyway_schema_history
    ADD CONSTRAINT flyway_schema_history_pk PRIMARY KEY (installed_rank);


--
-- Name: instructions instructions_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.instructions
    ADD CONSTRAINT instructions_pkey PRIMARY KEY (id);


--
-- Name: instructions instructions_post_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.instructions
    ADD CONSTRAINT instructions_post_id_key UNIQUE (post_id);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: posts posts_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.posts
    ADD CONSTRAINT posts_pkey PRIMARY KEY (id);


--
-- Name: self_test_checks self_test_checks_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.self_test_checks
    ADD CONSTRAINT self_test_checks_pkey PRIMARY KEY (id);


--
-- Name: self_tests self_tests_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.self_tests
    ADD CONSTRAINT self_tests_pkey PRIMARY KEY (id);


--
-- Name: service_windows service_windows_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_windows
    ADD CONSTRAINT service_windows_pkey PRIMARY KEY (id);


--
-- Name: sites sites_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sites
    ADD CONSTRAINT sites_pkey PRIMARY KEY (id);


--
-- Name: telemetry_batches telemetry_batches_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_batches
    ADD CONSTRAINT telemetry_batches_pkey PRIMARY KEY (id);


--
-- Name: telemetry_measurements telemetry_measurements_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_measurements
    ADD CONSTRAINT telemetry_measurements_pkey PRIMARY KEY (id);


--
-- Name: tenants tenants_code_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tenants
    ADD CONSTRAINT tenants_code_key UNIQUE (code);


--
-- Name: tenants tenants_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tenants
    ADD CONSTRAINT tenants_pkey PRIMARY KEY (id);


--
-- Name: threshold_profiles threshold_profiles_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.threshold_profiles
    ADD CONSTRAINT threshold_profiles_pkey PRIMARY KEY (id);


--
-- Name: tickets tickets_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tickets
    ADD CONSTRAINT tickets_pkey PRIMARY KEY (id);


--
-- Name: daily_aggregates uq_aggregates_post_date; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.daily_aggregates
    ADD CONSTRAINT uq_aggregates_post_date UNIQUE (post_id, aggregate_date);


--
-- Name: posts uq_posts_serial; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.posts
    ADD CONSTRAINT uq_posts_serial UNIQUE (tenant_id, serial_number);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: visits visits_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visits
    ADD CONSTRAINT visits_pkey PRIMARY KEY (id);


--
-- Name: flyway_schema_history_s_idx; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX flyway_schema_history_s_idx ON public.flyway_schema_history USING btree (success);


--
-- Name: idx_certificates_tenant; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_certificates_tenant ON public.certificates USING btree (tenant_id);


--
-- Name: idx_diagnostic_proposals_ticket; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_diagnostic_proposals_ticket ON public.diagnostic_proposals USING btree (ticket_id);


--
-- Name: idx_notifications_user; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_notifications_user ON public.notifications USING btree (tenant_id, user_id, created_at);


--
-- Name: uq_tickets_open_post_type; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uq_tickets_open_post_type ON public.tickets USING btree (post_id, type) WHERE ((status)::text <> ALL ((ARRAY['DONE'::character varying, 'CANCELLED'::character varying])::text[]));


--
-- Name: audit_log audit_log_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_log
    ADD CONSTRAINT audit_log_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: audit_log audit_log_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.audit_log
    ADD CONSTRAINT audit_log_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: business_settings business_settings_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.business_settings
    ADD CONSTRAINT business_settings_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id) ON DELETE CASCADE;


--
-- Name: certificates certificates_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.certificates
    ADD CONSTRAINT certificates_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: daily_aggregates daily_aggregates_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.daily_aggregates
    ADD CONSTRAINT daily_aggregates_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: daily_aggregates daily_aggregates_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.daily_aggregates
    ADD CONSTRAINT daily_aggregates_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: diagnostic_proposals diagnostic_proposals_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnostic_proposals
    ADD CONSTRAINT diagnostic_proposals_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: diagnostic_proposals diagnostic_proposals_decided_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnostic_proposals
    ADD CONSTRAINT diagnostic_proposals_decided_by_fkey FOREIGN KEY (decided_by) REFERENCES public.users(id);


--
-- Name: diagnostic_proposals diagnostic_proposals_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnostic_proposals
    ADD CONSTRAINT diagnostic_proposals_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: diagnostic_proposals diagnostic_proposals_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnostic_proposals
    ADD CONSTRAINT diagnostic_proposals_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: diagnostic_proposals diagnostic_proposals_ticket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diagnostic_proposals
    ADD CONSTRAINT diagnostic_proposals_ticket_id_fkey FOREIGN KEY (ticket_id) REFERENCES public.tickets(id);


--
-- Name: instructions instructions_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.instructions
    ADD CONSTRAINT instructions_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id) ON DELETE CASCADE;


--
-- Name: notifications notifications_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: notifications notifications_user_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.notifications
    ADD CONSTRAINT notifications_user_id_fkey FOREIGN KEY (user_id) REFERENCES public.users(id);


--
-- Name: posts posts_site_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.posts
    ADD CONSTRAINT posts_site_id_fkey FOREIGN KEY (site_id) REFERENCES public.sites(id);


--
-- Name: posts posts_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.posts
    ADD CONSTRAINT posts_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: posts posts_threshold_profile_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.posts
    ADD CONSTRAINT posts_threshold_profile_id_fkey FOREIGN KEY (threshold_profile_id) REFERENCES public.threshold_profiles(id);


--
-- Name: self_test_checks self_test_checks_self_test_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.self_test_checks
    ADD CONSTRAINT self_test_checks_self_test_id_fkey FOREIGN KEY (self_test_id) REFERENCES public.self_tests(id) ON DELETE CASCADE;


--
-- Name: self_tests self_tests_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.self_tests
    ADD CONSTRAINT self_tests_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: self_tests self_tests_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.self_tests
    ADD CONSTRAINT self_tests_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: self_tests self_tests_visit_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.self_tests
    ADD CONSTRAINT self_tests_visit_id_fkey FOREIGN KEY (visit_id) REFERENCES public.visits(id);


--
-- Name: service_windows service_windows_site_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.service_windows
    ADD CONSTRAINT service_windows_site_id_fkey FOREIGN KEY (site_id) REFERENCES public.sites(id) ON DELETE CASCADE;


--
-- Name: sites sites_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.sites
    ADD CONSTRAINT sites_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: telemetry_batches telemetry_batches_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_batches
    ADD CONSTRAINT telemetry_batches_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: telemetry_batches telemetry_batches_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_batches
    ADD CONSTRAINT telemetry_batches_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: telemetry_measurements telemetry_measurements_batch_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_measurements
    ADD CONSTRAINT telemetry_measurements_batch_id_fkey FOREIGN KEY (batch_id) REFERENCES public.telemetry_batches(id) ON DELETE CASCADE;


--
-- Name: telemetry_measurements telemetry_measurements_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_measurements
    ADD CONSTRAINT telemetry_measurements_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: telemetry_measurements telemetry_measurements_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.telemetry_measurements
    ADD CONSTRAINT telemetry_measurements_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: threshold_profiles threshold_profiles_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.threshold_profiles
    ADD CONSTRAINT threshold_profiles_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: tickets tickets_assignee_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tickets
    ADD CONSTRAINT tickets_assignee_id_fkey FOREIGN KEY (assignee_id) REFERENCES public.users(id);


--
-- Name: tickets tickets_created_by_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tickets
    ADD CONSTRAINT tickets_created_by_fkey FOREIGN KEY (created_by) REFERENCES public.users(id);


--
-- Name: tickets tickets_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tickets
    ADD CONSTRAINT tickets_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: tickets tickets_site_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tickets
    ADD CONSTRAINT tickets_site_id_fkey FOREIGN KEY (site_id) REFERENCES public.sites(id);


--
-- Name: tickets tickets_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.tickets
    ADD CONSTRAINT tickets_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: users users_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: visits visits_post_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visits
    ADD CONSTRAINT visits_post_id_fkey FOREIGN KEY (post_id) REFERENCES public.posts(id);


--
-- Name: visits visits_technician_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visits
    ADD CONSTRAINT visits_technician_id_fkey FOREIGN KEY (technician_id) REFERENCES public.users(id);


--
-- Name: visits visits_tenant_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visits
    ADD CONSTRAINT visits_tenant_id_fkey FOREIGN KEY (tenant_id) REFERENCES public.tenants(id);


--
-- Name: visits visits_ticket_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.visits
    ADD CONSTRAINT visits_ticket_id_fkey FOREIGN KEY (ticket_id) REFERENCES public.tickets(id);


--
-- PostgreSQL database dump complete
--

\unrestrict 4QlXeoUPBfS1ayaBrhfAAiMyyW2keHcxPnA23iz7AU0hatrAyQgU8X6006qAv8I

