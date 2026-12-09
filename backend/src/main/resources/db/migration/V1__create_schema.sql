-- Schema iniziale di SideQuest (Flyway, versione unica).
-- Il progetto non ha ancora un database in produzione: lo schema contiene gia' le decisioni finali
-- (nickname senza distinzione tra maiuscole e minuscole, ruoli USER e ADMIN, percorsi).
-- Lo storico delle modifiche resta nel controllo di versione.

-- Account della piattaforma (R01).
-- L'email e' salvata in minuscolo dal dominio: l'indice unico la rende univoca.
CREATE TABLE users (
    id            BIGSERIAL     PRIMARY KEY,
    email         VARCHAR(254)  NOT NULL,
    nickname      VARCHAR(30)   NOT NULL,
    password_hash VARCHAR(100)  NOT NULL,
    role          VARCHAR(20)   NOT NULL,
    first_name    VARCHAR(60),
    last_name     VARCHAR(60),
    bio           VARCHAR(500),
    enabled       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ   NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL,
    version       BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role  CHECK (role IN ('USER', 'ADMIN'))
);

-- Il nickname e' unico senza distinzione tra maiuscole e minuscole ("Giulia" e "giulia" sono lo stesso).
CREATE UNIQUE INDEX uq_users_nickname_ci ON users (lower(nickname));

-- Missioni e obiettivi (R02, R03).
CREATE TABLE missions (
    id               BIGSERIAL     PRIMARY KEY,
    author_id        BIGINT        NOT NULL REFERENCES users (id),
    title            VARCHAR(100)  NOT NULL,
    summary          VARCHAR(500)  NOT NULL,
    category         VARCHAR(20)   NOT NULL,
    mode             VARCHAR(20)   NOT NULL,
    duration_minutes INTEGER,
    latitude         DOUBLE PRECISION,
    longitude        DOUBLE PRECISION,
    place_name       VARCHAR(120),
    conditions       VARCHAR(1000),
    status           VARCHAR(20)   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL,
    updated_at       TIMESTAMPTZ   NOT NULL,
    published_at     TIMESTAMPTZ,
    archived_at      TIMESTAMPTZ,
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_missions_status   CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED')),
    CONSTRAINT ck_missions_mode     CHECK (mode IN ('ORDINARY', 'TIMED_SECRET')),
    -- Durata obbligatoria per le segrete (1 minuto - 24 ore), assente per le ordinarie.
    CONSTRAINT ck_missions_duration CHECK (
        (mode = 'TIMED_SECRET' AND duration_minutes BETWEEN 1 AND 1440)
        OR (mode = 'ORDINARY' AND duration_minutes IS NULL)),
    -- Luogo: entrambe le coordinate o nessuna.
    CONSTRAINT ck_missions_location CHECK (
        (latitude IS NULL AND longitude IS NULL)
        OR (latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180))
);

CREATE INDEX ix_missions_status   ON missions (status);
CREATE INDEX ix_missions_author   ON missions (author_id);
CREATE INDEX ix_missions_category ON missions (category);

CREATE TABLE objectives (
    id                BIGSERIAL     PRIMARY KEY,
    mission_id        BIGINT        NOT NULL REFERENCES missions (id) ON DELETE CASCADE,
    position          INTEGER       NOT NULL,
    title             VARCHAR(100)  NOT NULL,
    description       VARCHAR(1000),
    points            INTEGER       NOT NULL,
    mandatory         BOOLEAN       NOT NULL,
    verification_type VARCHAR(10)   NOT NULL,
    expected_answer   VARCHAR(200),
    CONSTRAINT ck_objectives_points CHECK (points BETWEEN 0 AND 1000),
    CONSTRAINT ck_objectives_verification CHECK (
        (verification_type = 'AUTO' AND expected_answer IS NOT NULL)
        OR (verification_type = 'REVIEW' AND expected_answer IS NULL))
);

CREATE INDEX ix_objectives_mission ON objectives (mission_id, position);

-- Partecipazioni e progressi (R04, R05).
CREATE TABLE participations (
    id             BIGSERIAL    PRIMARY KEY,
    mission_id     BIGINT       NOT NULL REFERENCES missions (id),
    participant_id BIGINT       NOT NULL REFERENCES users (id),
    status         VARCHAR(20)  NOT NULL,
    accepted_at    TIMESTAMPTZ  NOT NULL,
    deadline       TIMESTAMPTZ,
    closed_at      TIMESTAMPTZ,
    score          INTEGER      NOT NULL DEFAULT 0,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_participations_status CHECK (status IN
        ('ACCEPTED', 'IN_PROGRESS', 'AWAITING_REVIEW', 'COMPLETED', 'ABANDONED', 'EXPIRED')),
    CONSTRAINT ck_participations_deadline CHECK (deadline IS NULL OR deadline > accepted_at)
);

-- D3: al massimo una partecipazione attiva per utente e missione, anche con richieste concorrenti.
CREATE UNIQUE INDEX uq_participations_active
    ON participations (mission_id, participant_id)
    WHERE status IN ('ACCEPTED', 'IN_PROGRESS', 'AWAITING_REVIEW');

CREATE INDEX ix_participations_participant ON participations (participant_id);
CREATE INDEX ix_participations_open_deadline
    ON participations (deadline)
    WHERE deadline IS NOT NULL AND status IN ('ACCEPTED', 'IN_PROGRESS');

CREATE TABLE objective_progress (
    id               BIGSERIAL     PRIMARY KEY,
    participation_id BIGINT        NOT NULL REFERENCES participations (id) ON DELETE CASCADE,
    objective_id     BIGINT        NOT NULL REFERENCES objectives (id),
    status           VARCHAR(20)   NOT NULL,
    proof_text       VARCHAR(1000),
    proof_image      VARCHAR(100),
    attempts         INTEGER       NOT NULL,
    submitted_at     TIMESTAMPTZ   NOT NULL,
    reviewed_at      TIMESTAMPTZ,
    review_note      VARCHAR(500),
    CONSTRAINT uq_progress_objective UNIQUE (participation_id, objective_id),
    CONSTRAINT ck_progress_status CHECK (status IN ('PENDING_REVIEW', 'VERIFIED', 'REJECTED')),
    CONSTRAINT ck_progress_proof CHECK (proof_text IS NOT NULL OR proof_image IS NOT NULL)
);

-- Notifiche (R06).
CREATE TABLE notifications (
    id               BIGSERIAL    PRIMARY KEY,
    recipient_id     BIGINT       NOT NULL REFERENCES users (id),
    type             VARCHAR(40)  NOT NULL,
    message          VARCHAR(300) NOT NULL,
    mission_id       BIGINT,
    participation_id BIGINT,
    created_at       TIMESTAMPTZ  NOT NULL,
    read_at          TIMESTAMPTZ
);

CREATE INDEX ix_notifications_recipient ON notifications (recipient_id, created_at DESC);

-- Pacchetto E, R19: percorsi di missioni. Tabelle separate: il nucleo non le conosce.
CREATE TABLE paths (
    id           BIGSERIAL    PRIMARY KEY,
    author_id    BIGINT       NOT NULL REFERENCES users (id),
    title        VARCHAR(100) NOT NULL,
    summary      VARCHAR(500) NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    published_at TIMESTAMPTZ,
    archived_at  TIMESTAMPTZ,
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_paths_status CHECK (status IN ('DRAFT', 'PUBLISHED', 'ARCHIVED'))
);

CREATE INDEX ix_paths_status ON paths (status, published_at DESC);
CREATE INDEX ix_paths_author ON paths (author_id);

CREATE TABLE path_steps (
    id         BIGSERIAL PRIMARY KEY,
    path_id    BIGINT    NOT NULL REFERENCES paths (id) ON DELETE CASCADE,
    position   INTEGER   NOT NULL,
    mission_id BIGINT    NOT NULL REFERENCES missions (id)
);
-- Niente vincolo unico (path_id, mission_id): modificando una bozza Hibernate inserisce le nuove
-- tappe prima di cancellare le vecchie. L'unicita' delle missioni nel percorso la garantisce il dominio.

CREATE INDEX ix_path_steps_path ON path_steps (path_id, position);
CREATE INDEX ix_path_steps_mission ON path_steps (mission_id);
