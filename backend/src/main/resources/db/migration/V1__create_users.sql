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
    CONSTRAINT uq_users_email    UNIQUE (email),
    CONSTRAINT uq_users_nickname UNIQUE (nickname),
    CONSTRAINT ck_users_role     CHECK (role IN ('USER', 'MODERATOR', 'ADMIN'))
);
