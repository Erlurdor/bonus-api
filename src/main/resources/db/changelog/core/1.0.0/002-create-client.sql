-- liquibase formatted sql
-- changeset bonus-api:002-create-client

CREATE TABLE bonus.client (
    id         BIGSERIAL   NOT NULL,
    name       varchar(32) NOT NULL CHECK(LENGTH(TRIM(name)) > 0),
    surname    varchar(32) CHECK(LENGTH(TRIM(surname)) > 0),
    patronymic varchar(32) CHECK(LENGTH(TRIM(patronymic)) > 0),
    birthday   date,
    PRIMARY KEY (id)
);

COMMENT ON TABLE  bonus.client             IS 'Клиент, участвующий в бонусной системе';
COMMENT ON COLUMN bonus.client.name        IS 'Имя клиента';
COMMENT ON COLUMN bonus.client.surname     IS 'Фамилия клиента';
COMMENT ON COLUMN bonus.client.patronymic  IS 'Отчество клиента';
COMMENT ON COLUMN bonus.client.birthday    IS 'День рождения';
