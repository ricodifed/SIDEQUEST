-- La traccia chiede funzioni amministrative (R01), che ha il ruolo ADMIN; la moderazione dei
-- contenuti e' il pacchetto C, non assegnato. Il ruolo MODERATOR non dava permessi propri e si toglie:
-- chi lo aveva torna USER.
UPDATE users SET role = 'USER' WHERE role = 'MODERATOR';
ALTER TABLE users DROP CONSTRAINT ck_users_role;
ALTER TABLE users ADD CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'));
