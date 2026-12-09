-- Il nickname e' unico senza distinzione tra maiuscole e minuscole ("Giulia" e "giulia" sono lo
-- stesso nickname): lo stesso controllo che fa il service, garantito anche con richieste simultanee.
ALTER TABLE users DROP CONSTRAINT uq_users_nickname;
CREATE UNIQUE INDEX uq_users_nickname_ci ON users (lower(nickname));
