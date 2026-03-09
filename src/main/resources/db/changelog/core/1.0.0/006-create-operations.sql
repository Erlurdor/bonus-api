-- liquibase formatted sql
-- changeset bonus-api:006-create-operations

CREATE TABLE bonus.operations (
    id                 BIGSERIAL                NOT NULL,
    external_id        varchar(64)              UNIQUE,
    date_create        timestamp with time zone DEFAULT NOW() NOT NULL,
    amount             int8                     NOT NULL CHECK(amount > 0),
    id_operation_type  int4                     NOT NULL,
    id_operation_state int4                     NOT NULL,
    id_card            int8                     NOT NULL,
    id_operation       int8,
    PRIMARY KEY (id)
);

COMMENT ON TABLE  bonus.operations              IS 'Таблица операция с балансом карт';
COMMENT ON COLUMN bonus.operations.external_id  IS 'Внешний ID транзакции для обеспечения идемпотентности';
COMMENT ON COLUMN bonus.operations.date_create  IS 'Дата создания';
COMMENT ON COLUMN bonus.operations.amount       IS 'Сумма изменения баланса в положительном виде';
COMMENT ON COLUMN bonus.operations.id_operation IS 'Ссылка на исходную операцию (актуально при возвратах)';

ALTER TABLE bonus.operations
    ADD CONSTRAINT operation_state_operations_fk FOREIGN KEY (id_operation_state) REFERENCES bonus.operation_state (id);
ALTER TABLE bonus.operations
    ADD CONSTRAINT operations_card_fk FOREIGN KEY (id_card) REFERENCES bonus.card (id);
ALTER TABLE bonus.operations
    ADD CONSTRAINT operations_id_operation_fk FOREIGN KEY (id_operation) REFERENCES bonus.operations (id);
ALTER TABLE bonus.operations
    ADD CONSTRAINT operations_operation_type_fk FOREIGN KEY (id_operation_type) REFERENCES bonus.operation_type (id);
