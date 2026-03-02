CREATE SCHEMA IF NOT EXISTS bonus;



CREATE TABLE bonus.client (
                              id         BIGSERIAL NOT NULL,
                              name       varchar(32) NOT NULL CHECK(LENGTH(TRIM(name)) > 0),
                              surname    varchar(32) CHECK(LENGTH(TRIM(surname)) > 0),
                              patronymic varchar(32) CHECK(LENGTH(TRIM(patronymic)) > 0),
                              birthday   date,
                              PRIMARY KEY (id));
COMMENT ON TABLE bonus.client IS 'Клиент, участвующий в бонусной системе';
COMMENT ON COLUMN bonus.client.name IS 'Имя клиента';
COMMENT ON COLUMN bonus.client.surname IS 'Фамилия клиента';
COMMENT ON COLUMN bonus.client.patronymic IS 'Отчество клиента';
COMMENT ON COLUMN bonus.client.birthday IS 'День рождения';



CREATE TABLE bonus.operation_state (
                                       id   SERIAL NOT NULL,
                                       name varchar(32) NOT NULL,
                                       PRIMARY KEY (id));
COMMENT ON TABLE bonus.operation_state IS 'Состояния операции';
COMMENT ON COLUMN bonus.operation_state.name IS 'Описание';



CREATE TABLE bonus.operation_type (
                                      id   SERIAL NOT NULL,
                                      name varchar(32) NOT NULL,
                                      PRIMARY KEY (id));
COMMENT ON TABLE bonus.operation_type IS 'Тип операции';
COMMENT ON COLUMN bonus.operation_type.id IS 'Идентификатор типа';
COMMENT ON COLUMN bonus.operation_type.name IS 'Описание типа';



CREATE TABLE bonus.card (
                            id          BIGSERIAL NOT NULL,
                            card_name   varchar(32) NOT NULL,
                            date_create timestamp with time zone DEFAULT NOW() NOT NULL,
                            number      varchar(36) NOT NULL UNIQUE,
                            balance     int8 DEFAULT 0 NOT NULL CHECK(balance >= 0),
                            version     int8 DEFAULT 0 NOT NULL,
                            id_client   int8 NOT NULL,
                            PRIMARY KEY (id));
COMMENT ON TABLE bonus.card IS 'Карта лояльности клиента';
COMMENT ON COLUMN bonus.card.card_name IS 'Наименование карты';
COMMENT ON COLUMN bonus.card.date_create IS 'Дата создания карты';
COMMENT ON COLUMN bonus.card.number IS 'Номер карты пользователя';
COMMENT ON COLUMN bonus.card.balance IS 'Баланс карты в минимальных единицах';
COMMENT ON COLUMN bonus.card.version IS 'Версия записи для optimistic locking';
ALTER TABLE bonus.card ADD CONSTRAINT card_client_fk FOREIGN KEY (id_client) REFERENCES bonus.client (id);



CREATE TABLE bonus.operations (
                                  id                 BIGSERIAL NOT NULL,
                                  external_id        varchar(64) UNIQUE,
                                  date_create        timestamp with time zone DEFAULT NOW() NOT NULL,
                                  amount             int8 NOT NULL CHECK(amount > 0),
                                  id_operation_type  int4 NOT NULL,
                                  id_operation_state int4 NOT NULL,
                                  id_card            int8 NOT NULL,
                                  id_operation       int8,
                                  PRIMARY KEY (id));
COMMENT ON COLUMN bonus.operations.external_id IS 'Внешний ID транзакции для обеспечения идемпотентности';
COMMENT ON TABLE bonus.operations IS 'Таблица операция с балансом карт';
COMMENT ON COLUMN bonus.operations.date_create IS 'Дата создания';
COMMENT ON COLUMN bonus.operations.amount IS 'Сумма изменения баланса в положительном виде';
COMMENT ON COLUMN bonus.operations.id_operation IS 'Ссылка на исходную операцию (актуально при возвратах)';
ALTER TABLE bonus.operations ADD CONSTRAINT operation_state_operations_fk FOREIGN KEY (id_operation_state) REFERENCES bonus.operation_state (id);
ALTER TABLE bonus.operations ADD CONSTRAINT operations_card_fk FOREIGN KEY (id_card) REFERENCES bonus.card (id);
ALTER TABLE bonus.operations ADD CONSTRAINT operations_id_operation_fk FOREIGN KEY (id_operation) REFERENCES bonus.operations (id);
ALTER TABLE bonus.operations ADD CONSTRAINT operations_operation_type_fk FOREIGN KEY (id_operation_type) REFERENCES bonus.operation_type (id);



INSERT INTO bonus.operation_state (id, name)
VALUES
    (1, 'ACTIVE'),
    (2, 'REVERSED');



INSERT INTO bonus.operation_type (id, name)
VALUES
    (1, 'ACCRUAL'),
    (2, 'DEBIT'),
    (3, 'REVERSAL');
