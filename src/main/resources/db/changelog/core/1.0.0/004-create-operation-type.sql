-- liquibase formatted sql
-- changeset bonus-api:004-create-operation-type

CREATE TABLE bonus.operation_type (
    id   SERIAL      NOT NULL,
    name varchar(32) NOT NULL,
    PRIMARY KEY (id)
);

COMMENT ON TABLE  bonus.operation_type      IS 'Тип операции';
COMMENT ON COLUMN bonus.operation_type.id   IS 'Идентификатор типа';
COMMENT ON COLUMN bonus.operation_type.name IS 'Описание типа';

INSERT INTO bonus.operation_type (id, name)
VALUES
    (1, 'ACCRUAL'),
    (2, 'DEBIT'),
    (3, 'REVERSAL');

SELECT setval('bonus.operation_type_id_seq', (SELECT MAX(id) FROM bonus.operation_type));
