-- liquibase formatted sql
-- changeset bonus-api:003-create-operation-state

CREATE TABLE bonus.operation_state (
    id   SERIAL      NOT NULL,
    name varchar(32) NOT NULL,
    PRIMARY KEY (id)
);

COMMENT ON TABLE  bonus.operation_state      IS 'Состояния операции';
COMMENT ON COLUMN bonus.operation_state.name IS 'Описание';

INSERT INTO bonus.operation_state (id, name)
VALUES
    (1, 'ACTIVE'),
    (2, 'REVERSED');

SELECT setval('bonus.operation_state_id_seq', (SELECT MAX(id) FROM bonus.operation_state));
