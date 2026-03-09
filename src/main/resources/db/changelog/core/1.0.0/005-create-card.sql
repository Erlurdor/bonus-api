-- liquibase formatted sql
-- changeset bonus-api:005-create-card

CREATE TABLE bonus.card (
    id          BIGSERIAL                NOT NULL,
    card_name   varchar(32)              NOT NULL,
    date_create timestamp with time zone DEFAULT NOW() NOT NULL,
    number      varchar(36)              NOT NULL UNIQUE,
    balance     int8                     DEFAULT 0 NOT NULL CHECK(balance >= 0),
    version     int8                     DEFAULT 0 NOT NULL,
    id_client   int8                     NOT NULL,
    PRIMARY KEY (id)
);

COMMENT ON TABLE  bonus.card             IS 'Карта лояльности клиента';
COMMENT ON COLUMN bonus.card.card_name   IS 'Наименование карты';
COMMENT ON COLUMN bonus.card.date_create IS 'Дата создания карты';
COMMENT ON COLUMN bonus.card.number      IS 'Номер карты пользователя';
COMMENT ON COLUMN bonus.card.balance     IS 'Баланс карты в минимальных единицах';
COMMENT ON COLUMN bonus.card.version     IS 'Версия записи для optimistic locking';

ALTER TABLE bonus.card
    ADD CONSTRAINT card_client_fk FOREIGN KEY (id_client) REFERENCES bonus.client (id);
