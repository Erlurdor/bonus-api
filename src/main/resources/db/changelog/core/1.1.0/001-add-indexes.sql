-- liquibase formatted sql

-- changeset bonus-api:1.1.0-001 runInTransaction:false
-- comment: Составной индекс для history-запроса: покрывает WHERE id_card=? ORDER BY date_create DESC LIMIT/OFFSET одним index range scan без отдельного шага сортировки
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_card_date_create
    ON bonus.operations (id_card, date_create DESC);

-- changeset bonus-api:1.1.0-002 runInTransaction:false
-- comment: Частичный индекс для проверки существования возврата (existsByOriginalOperation). Покрывает только строки, где id_operation IS NOT NULL — меньшинство от всех записей, индекс компактнее и лучше помещается в кеш
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_operation
    ON bonus.operations (id_operation)
    WHERE id_operation IS NOT NULL;

-- changeset bonus-api:1.1.0-003 runInTransaction:false
-- comment: FK-индекс для id_operation_state. PostgreSQL не создаёт индексы для FK-столбцов автоматически. Нужен для проверки целостности при UPDATE/DELETE в operation_state и будущих фильтраций по состоянию
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_operation_state
    ON bonus.operations (id_operation_state);

-- changeset bonus-api:1.1.0-004 runInTransaction:false
-- comment: FK-индекс для id_operation_type. Та же логика, что у idx_operations_id_operation_state
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_operation_type
    ON bonus.operations (id_operation_type);

-- changeset bonus-api:1.1.0-005 runInTransaction:false
-- comment: FK-индекс для card.id_client. Нужен для проверки целостности при удалении/обновлении клиента и будущих запросов «все карты клиента»
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_card_id_client
    ON bonus.card (id_client);
