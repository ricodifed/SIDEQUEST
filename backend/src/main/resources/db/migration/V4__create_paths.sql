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
