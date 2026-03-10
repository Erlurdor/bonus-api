# bonus-api

> Бонусный сервер — REST-сервис по контролю и проводке бонусов клиента.
> Тестовое задание для компании ARTIX.

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen?logo=springboot)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue?logo=postgresql)](https://www.postgresql.org/)
[![Liquibase](https://img.shields.io/badge/Liquibase-4.x-orange)](https://www.liquibase.org/)

---

## Содержание

- [Обзор](#обзор)
- [Архитектура](#архитектура)
- [Быстрый старт](#быстрый-старт)
- [Конфигурация](#конфигурация)
- [API Reference](#api-reference)
- [Авторизация и безопасность](#авторизация-и-безопасность)
- [Swagger UI](#swagger-ui)
- [Этап 4: Оптимизация производительности](#этап-4-оптимизация-производительности)
- [Мониторинг](#мониторинг)
- [Тестирование](#тестирование)

---

## Обзор

Сервис реализует все 4 этапа технического задания:

| Этап | Описание | Статус |
|------|----------|--------|
| 1 | REST API: начисление, списание, возврат бонусов, баланс, история операций | ✅ |
| 2 | Автоматическая миграция схемы БД через Liquibase | ✅ |
| 3 | Авторизация через JWT + ролевое разграничение доступа (READ / WRITE) | ✅ |
| 4 | Инспекция запросов, индексы, устранение N+1, кеш справочников, HikariCP tuning | ✅ |

---

## Архитектура

### Технологический стек

| Компонент | Технология | Версия |
|-----------|-----------|--------|
| Framework | Spring Boot | 3.2.0 |
| ORM | Spring Data JPA / Hibernate | — |
| БД | PostgreSQL | 16 |
| Миграции | Liquibase | 4.x |
| Безопасность | Spring Security + JWT (JJWT) | 0.12.6 |
| API-документация | SpringDoc OpenAPI / Swagger UI | 2.3.0 |
| Мониторинг | Spring Boot Actuator | — |
| Сборка | Gradle | 8.x |

### Почему PostgreSQL?

**PostgreSQL выбран по следующим причинам:**

1. **ACID + MVCC** — критично для балансовых операций. `@Version` (optimistic locking) + `@Retryable` гарантируют консистентность при конкурентных начислениях.
2. **`timestamptz`** — хранение дат с timezone без потери информации, что важно для многорегиональных систем.
3. **`CONCURRENTLY`-индексы** — построение индексов без блокировки таблицы на запись (производственная важность при rolling migrations).
4. **Partial indexes** — компактные индексы только для подмножества строк (`WHERE id_operation IS NOT NULL`).
5. **CHECK constraints** — `CHECK(balance >= 0)`, `CHECK(amount > 0)` на уровне БД: дополнительный уровень защиты данных.
6. **Первоклассная поддержка** в экосистеме Spring Data JPA, Liquibase, Testcontainers.

### Схема базы данных

Все объекты размещены в схеме `bonus`.

```
bonus.client          — клиент бонусной системы (ФИО, дата рождения)
bonus.card            — карта лояльности (номер, баланс, версия, привязка к клиенту)
bonus.operation_type  — справочник типов: ACCRUAL (1), DEBIT (2), REVERSAL (3)
bonus.operation_state — справочник состояний: ACTIVE (1), REVERSED (2)
bonus.operations      — история операций с балансом
```

**ERD (упрощённо):**

```
client (1) ──< card (1) ──< operations
                              ├── operation_type  (FK: id_operation_type)
                              ├── operation_state (FK: id_operation_state)
                              └── operations (self-ref FK: id_operation → REVERSAL)
```

**Ключевые ограничения:**

| Таблица | Ограничение | Назначение |
|---------|------------|-----------|
| `card` | `balance >= 0` | Баланс не может быть отрицательным |
| `card` | `version` (`@Version`) | Optimistic locking при конкурентных изменениях баланса |
| `operations` | `amount > 0` | Сумма всегда положительная; направление определяется типом |
| `operations` | `UNIQUE(external_id)` | Идемпотентность: повторный запрос не создаёт дубль |
| `operations` | `id_operation` (self-ref FK) | Ссылка на исходную операцию для REVERSAL |

---

## Быстрый старт

### Предварительные требования

- **Docker Desktop** ≥ 4.x (для PostgreSQL)
- **Java** 21+
- **Gradle** 8.x или wrapper `./gradlew`

### 1. Поднять PostgreSQL

```bash
docker-compose up -d
```

Запустится контейнер `bonus-postgres` на порту `5432`. Liquibase применит все миграции автоматически при старте приложения.

### 2. Задать переменные окружения

```bash
# База данных
export DB_URL=jdbc:postgresql://localhost:5432/postgres
export DB_USERNAME=postgres
export DB_PASSWORD=postgres

# JWT
export JWT_SECRET=your-256-bit-secret-key-at-least-32-characters-long!!
export JWT_EXPIRATION_MS=3600000   # 1 час в миллисекундах

# API-ключи (произвольные строки; хранить как секреты)
export API_KEY_READ=your-read-only-api-key
export API_KEY_WRITE=your-read-write-api-key
```

> **Важно**: `JWT_SECRET` должен быть не короче 32 символов (256 бит) для алгоритма HS256. Дефолтное значение из `application.yml` **не пригодно для production**.

### 3. Запустить приложение

```bash
./gradlew bootRun
```

Или собрать JAR и запустить:

```bash
./gradlew build -x test
java -jar build/libs/bonus-api-1.0-SNAPSHOT.jar
```

Приложение поднимется на `http://localhost:8080` (или по значению `SERVER_PORT`).

---

## Конфигурация

Все параметры конфигурируются через переменные окружения. В `application.yml` заданы безопасные дефолты для локальной разработки.

| Переменная | Дефолт (local) | Описание |
|-----------|---------------|----------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/postgres` | JDBC URL базы данных |
| `DB_USERNAME` | `postgres` | Пользователь БД |
| `DB_PASSWORD` | `postgres` | Пароль БД |
| `SERVER_PORT` | `8080` | HTTP-порт сервера |
| `JWT_SECRET` | `defaultDevSecretKey...` | Секрет подписи JWT (HS256, мин. 32 символа) |
| `JWT_EXPIRATION_MS` | `3600000` | TTL токена в мс (по умолчанию 1 час) |
| `API_KEY_READ` | — | API-ключ для роли READ |
| `API_KEY_WRITE` | — | API-ключ для роли WRITE |

### Окружения

| Параметр | local | dev / test | production |
|---------|-------|-----------|-----------|
| БД | docker-compose + дефолты | Managed PostgreSQL | RDS / Cloud PostgreSQL |
| `JWT_SECRET` | Dev-дефолт | Случайный, ≥ 32 символа | Из Secret Manager / K8s Secrets, ротация |
| API-ключи | Любые строки в env | Через env vars / CI secrets | Vault / K8s Secrets |
| `maximum-pool-size` | 10 | 10–20 в зависимости от CPU | Подобрать по `(2 × cores) + disk_count` |

---

## API Reference

**Базовый URL:** `http://localhost:8080/api`
**Swagger UI:** `http://localhost:8080/swagger-ui.html`
**OpenAPI spec:** `http://localhost:8080/v3/api-docs`

---

### Аутентификация

#### `POST /api/auth/token`

Обмен API-ключа на JWT Bearer токен. Токен передаётся в заголовке `Authorization: Bearer <token>` для всех последующих запросов.

**Request body:**
```json
{
  "apiKey": "your-api-key"
}
```

**Response 200:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "role": "WRITE",
  "expiresInMs": 3600000
}
```

**Response 401:**
```json
{
  "timestamp": "2026-03-10T12:00:00+03:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Invalid API key",
  "details": []
}
```

---

### Операции с бонусами

#### `POST /api/bonus/operations`

Создание операции начисления (ACCRUAL) или списания (DEBIT) бонусов.

> **Требует роль: WRITE** — заголовок `Authorization: Bearer <write-token>`

**Request body:**
```json
{
  "cardNumber": "CARD-001",
  "amount": 500,
  "externalId": "order-12345",
  "type": "ACCRUAL"
}
```

| Поле | Тип | Ограничения | Описание |
|------|-----|------------|----------|
| `cardNumber` | `string` | Не пустой | Номер карты клиента |
| `amount` | `long` | > 0 | Сумма в минимальных единицах |
| `externalId` | `string` | Не пустой, уникальный | Идентификатор транзакции во внешней системе |
| `type` | `enum` | `ACCRUAL` или `DEBIT` | Тип операции |

**Response 201:**
```json
{
  "operationId": 42,
  "cardNumber": "CARD-001",
  "amount": 500,
  "newAmount": 1500,
  "operationType": "ACCRUAL",
  "operationState": "ACTIVE",
  "dateCreate": "2026-03-10T12:00:00+03:00"
}
```

> **Идемпотентность:** повторный запрос с тем же `externalId` вернёт результат первоначальной операции без изменения баланса.

---

#### `POST /api/bonus/operations/{operationId}/reversal`

Возврат ранее выполненной операции.

> **Требует роль: WRITE**

| Сценарий | Результат |
|---------|----------|
| Возврат ACCRUAL | Баланс уменьшается на сумму исходного начисления |
| Возврат DEBIT | Баланс увеличивается на сумму исходного списания |
| Возврат REVERSAL | **Запрещён** → HTTP 400 |
| Повторный возврат | **Запрещён** → HTTP 400 |

**Response 201:**
```json
{
  "operationId": 43,
  "cardNumber": "CARD-001",
  "amount": 500,
  "newAmount": 1000,
  "operationType": "REVERSAL",
  "operationState": "ACTIVE",
  "dateCreate": "2026-03-10T12:05:00+03:00"
}
```

---

#### `GET /api/bonus/{cardNumber}/balance`

Текущий баланс бонусов по номеру карты.

> **Требует роль: READ**

**Response 200:**
```json
{
  "cardNumber": "CARD-001",
  "balance": 1000
}
```

---

#### `GET /api/bonus/{cardNumber}/history?page=0&size=10`

Постраничная история операций по карте, отсортированная по дате создания (новые — первыми).

> **Требует роль: READ**

| Query-параметр | По умолчанию | Описание |
|---------------|-------------|----------|
| `page` | `0` | Номер страницы (нумерация с 0) |
| `size` | `10` | Количество записей на странице |

**Response 200:**
```json
{
  "content": [
    {
      "operationId": 43,
      "cardNumber": "CARD-001",
      "amount": 500,
      "newAmount": 1000,
      "operationType": "REVERSAL",
      "operationState": "ACTIVE",
      "dateCreate": "2026-03-10T12:05:00+03:00"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 5,
  "totalPages": 1,
  "last": true
}
```

---

### Коды ошибок

Все ошибки возвращаются в едином формате `ErrorResponse`:

```json
{
  "timestamp": "2026-03-10T12:00:00+03:00",
  "status": 404,
  "error": "Not Found",
  "message": "Card not found: CARD-001",
  "details": []
}
```

| HTTP-статус | Причина |
|------------|---------|
| `400 Bad Request` | Ошибка валидации, недостаточный баланс, повторный / невалидный возврат |
| `401 Unauthorized` | Отсутствует или невалидный Bearer-токен |
| `403 Forbidden` | Недостаточно прав (например, READ-токен на POST-эндпоинт) |
| `404 Not Found` | Карта или операция не найдена |
| `409 Conflict` | Конкурентный конфликт после исчерпания попыток `@Retryable` |
| `500 Internal Server Error` | Непредвиденная ошибка сервера |

---

## Авторизация и безопасность

### Схема auth-потока

```
┌──────────┐  POST /api/auth/token    ┌─────────────────┐
│  Client  │ ──── { apiKey } ───────> │  AuthController │
│          │ <── { token, role } ──── │                 │
│          │                          └─────────────────┘
│          │  GET/POST /api/bonus/**
│          │ ──── Bearer <token> ───> ┌──────────────────────┐
│          │ <── resource / error ─── │  JwtAuthFilter       │
└──────────┘                          │  → SecurityContext   │
                                      └──────────────────────┘
```

**Шаг 1: Получение токена**

```bash
curl -X POST http://localhost:8080/api/auth/token \
  -H "Content-Type: application/json" \
  -d '{"apiKey": "your-write-api-key"}'
```

**Шаг 2: Использование токена**

```bash
# Начислить бонусы
curl -X POST http://localhost:8080/api/bonus/operations \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"cardNumber":"CARD-001","amount":500,"externalId":"ord-1","type":"ACCRUAL"}'

# Получить баланс (достаточно READ-токена)
curl http://localhost:8080/api/bonus/CARD-001/balance \
  -H "Authorization: Bearer <token>"
```

### Структура JWT

Токены подписываются алгоритмом **HS256** секретом из `JWT_SECRET`. Payload токена:

```json
{
  "sub": "WRITE",
  "role": "WRITE",
  "iat": 1709000000,
  "exp": 1709003600
}
```

Токен не содержит персональных данных — только роль и временны́е метки.

### Матрица доступа (Access Control Matrix)

| Эндпоинт | Метод | Необходимая роль |
|---------|-------|-----------------|
| `/api/auth/token` | POST | Публичный |
| `/swagger-ui/**`, `/v3/api-docs/**` | GET | Публичный |
| `/actuator/**` | GET | Публичный |
| `/api/bonus/operations` | POST | **WRITE** |
| `/api/bonus/operations/{id}/reversal` | POST | **WRITE** |
| `/api/bonus/{cardNumber}/balance` | GET | **READ** |
| `/api/bonus/{cardNumber}/history` | GET | **READ** |

> **WRITE включает READ:** токен с ролью WRITE авторизован и для всех GET-эндпоинтов.

### Настройка API-ключей

API-ключи задаются в `application.yml` через переменные окружения:

```yaml
app:
  security:
    jwt:
      api-keys:
        ${API_KEY_READ}: READ
        ${API_KEY_WRITE}: WRITE
```

Каждый ключ маппируется на роль. Можно добавлять произвольное количество ключей — например, отдельные ключи для каждой внешней системы с одной и той же ролью.

---

## Swagger UI

Swagger UI доступен по адресу: **`http://localhost:8080/swagger-ui.html`**

OpenAPI-спецификация (JSON): `http://localhost:8080/v3/api-docs`

**Как авторизоваться в Swagger:**

1. Откройте `http://localhost:8080/swagger-ui.html`
2. Разверните раздел **Authentication → POST /api/auth/token**
3. Выполните запрос с вашим API-ключом (`API_KEY_READ` или `API_KEY_WRITE`)
4. Скопируйте значение поля `token` из ответа
5. Нажмите кнопку **Authorize** в правом верхнем углу
6. В поле **Value** введите токен (без префикса `Bearer `)
7. Нажмите **Authorize** → **Close**

Все последующие запросы через Swagger UI будут автоматически отправляться с заголовком `Authorization: Bearer <token>`.

---

## Оптимизация производительности

### Анализ запросов до оптимизации

#### Поиск карты по номеру

Использует неявный UNIQUE-индекс по столбцу `number` — запрос оптимален на старте:

```
Index Scan using card_number_key on card c  (cost=0.15..8.17 rows=1 width=98) (actual time=0.022..0.023 rows=1.00 loops=1)
  Index Cond: ((number)::text = '1'::text)
  Index Searches: 1
  Buffers: shared hit=2
Planning Time: 0.078 ms
Execution Time: 0.040 ms
```

#### Поиск операции по externalId

`Seq Scan` по всей таблице операций (до накопления данных):

```
Seq Scan on operations o  (cost=0.00..1.06 rows=1 width=194) (actual time=0.084..0.088 rows=1.00 loops=1)
  Filter: ((external_id)::text = 'test3'::text)
  Rows Removed by Filter: 4
  Buffers: shared hit=1
Planning Time: 0.227 ms
Execution Time: 0.112 ms
```

`UNIQUE`-ограничение на `external_id` создаёт неявный индекс → при наличии данных запрос переходит на `Index Scan`.

#### Запрос истории операций

До добавления составного индекса — `Seq Scan` на `id_card` + отдельный шаг `Sort`:

```
Sort  (cost=17.45..17.46 rows=1 width=366) (actual time=0.055..0.056 rows=0.00 loops=1)
  Sort Key: o.date_create DESC
  Sort Method: quicksort  Memory: 25kB
  Buffers: shared hit=1
  ->  Nested Loop Left Join  (cost=0.30..17.44 rows=1 width=366) (actual time=0.030..0.031 rows=0.00 loops=1)
        Buffers: shared hit=1
        ->  Nested Loop Left Join  (cost=0.15..9.25 rows=1 width=280) (actual time=0.030..0.030 rows=0.00 loops=1)
              Buffers: shared hit=1
              ->  Seq Scan on operations o  (cost=0.00..1.06 rows=1 width=194) (actual time=0.030..0.030 rows=0.00 loops=1)
                    Filter: (id_card = 1)
                    Rows Removed by Filter: 5
                    Buffers: shared hit=1
              ->  Index Scan using operation_type_pkey on operation_type ot  (cost=0.15..8.17 rows=1 width=86) (never executed)
                    Index Cond: (id = o.id_operation_type)
        ->  Index Scan using operation_state_pkey on operation_state os  (cost=0.15..8.17 rows=1 width=86) (never executed)
              Index Cond: (id = o.id_operation_state)
Planning Time: 0.396 ms
Execution Time: 0.115 ms
```

После добавления `idx_operations_id_card_date_create`: один `Index Scan` без шага сортировки.

---

### Добавленные индексы

**Миграция:** `src/main/resources/db/changelog/core/1.1.0/001-add-indexes.sql`

> Все индексы создаются с `CREATE INDEX CONCURRENTLY` и Liquibase-атрибутом `runInTransaction:false`.
>
> **Почему `CONCURRENTLY`:** стандартное создание индекса берёт ACCESS SHARE lock и блокирует запись на таблицу на всё время построения. `CONCURRENTLY` строит индекс в два прохода без блокировки — критично для rolling migrations в production. PostgreSQL не допускает `CONCURRENTLY` внутри транзакции, поэтому Liquibase changeset обязательно должен иметь `runInTransaction:false`.

#### 1. Составной индекс для history-запроса (приоритет 1)

```sql
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_card_date_create
    ON bonus.operations (id_card, date_create DESC);
```

**Зачем:** запрос `WHERE id_card = ? ORDER BY date_create DESC LIMIT ? OFFSET ?` без индекса выполнял Seq Scan + Sort. Составной индекс с `date_create DESC` (порядок совпадает с `ORDER BY`) покрывает оба условия одним Index Range Scan без шага сортировки. Ведущий столбец `id_card` также ускоряет COUNT-запрос пагинации.

#### 2. Частичный индекс для проверки существования возврата (приоритет 2)

```sql
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_operation
    ON bonus.operations (id_operation)
    WHERE id_operation IS NOT NULL;
```

**Зачем:** `existsByOriginalOperation` выполнял Seq Scan по всей таблице. Столбец `id_operation` заполнен только у операций типа REVERSAL (меньшинство от общего числа записей). Частичный индекс `WHERE id_operation IS NOT NULL` покрывает только эти строки — индекс значительно компактнее и лучше помещается в page cache PostgreSQL.

#### 3. FK-индекс для id_operation_state

```sql
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_operation_state
    ON bonus.operations (id_operation_state);
```

#### 4. FK-индекс для id_operation_type

```sql
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_operations_id_operation_type
    ON bonus.operations (id_operation_type);
```

**Зачем (3 и 4):** PostgreSQL — в отличие от MySQL — **не создаёт индексы для FK-столбцов автоматически**. Без этих индексов UPDATE/DELETE в справочных таблицах `operation_state` / `operation_type` требуют Seq Scan по всей таблице `operations` для проверки ссылочной целостности. Также потребуются при будущих фильтрах по типу и состоянию операции.

#### 5. FK-индекс для связи карта → клиент

```sql
CREATE INDEX CONCURRENTLY IF NOT EXISTS idx_card_id_client
    ON bonus.card (id_client);
```

**Зачем:** та же логика — FK без индекса. Потребуется при запросах «все карты клиента» и при каскадных операциях с клиентами.

---

### Устранение проблемы N+1

**Проблема:** при загрузке страницы истории `getHistory()` Hibernate сначала выполнял 1 запрос для получения списка операций, затем на каждую операцию — по 2 дополнительных lazy-load запроса для `operationType` и `operationState` (обращения из mapper-а). Итого: `1 + N×2` запросов на страницу.

**Решение:** аннотация `@EntityGraph` на методе репозитория:

```java
// OperationRepository.java
@EntityGraph(attributePaths = {"operationType", "operationState"})
Page<Operation> findByCardOrderByDateCreateDesc(Card card, Pageable pageable);
```

Результат — **один** LEFT JOIN запрос вместо `1 + N×2`:

```sql
SELECT o.*, ot.*, os.*
FROM bonus.operations o
LEFT JOIN bonus.operation_type ot ON o.id_operation_type = ot.id
LEFT JOIN bonus.operation_state os ON o.id_operation_state = os.id
WHERE o.id_card = ?
ORDER BY o.date_create DESC
LIMIT ? OFFSET ?
```

**Почему не `JOIN FETCH` в `@Query`:** JPQL `JOIN FETCH` + `Pageable` провоцирует Hibernate warning `HHH90003004` — Hibernate применяет `LIMIT`/`OFFSET` в памяти (загружает все строки из БД, потом обрезает в heap), что значительно хуже, чем N+1. `@EntityGraph` лишён этого недостатка: Spring Data генерирует отдельный упрощённый COUNT-запрос без JOIN.

---

### Кеширование справочных данных

**Проблема:** `operation_type` и `operation_state` — неизменяемые справочные таблицы с 2–3 строками, но Hibernate загружал их из БД через прокси при каждой операции.

**Решение:** `ReferenceDataService` с `@Cacheable` (`src/main/java/github/erlurdor/service/bonus/ReferenceDataService.java`):

```java
@Cacheable("operationTypes")
@Transactional(readOnly = true)
public OperationType getOperationType(OperationTypeEnum type) {
    return operationTypeRepository.findById(type.id())
            .orElseThrow(...);
}
```

После первого обращения значения кешируются в памяти (Spring Cache, SimpleCache по умолчанию). Последующие вызовы — без обращения к БД.

**Почему вынесено в отдельный `@Service`:** Spring AOP реализован через proxy-объекты. Вызов `this.method()` внутри того же класса минует proxy — `@Cacheable` не сработает. Выделение в отдельный bean (`ReferenceDataService`) решает эту проблему: вызов проходит через proxy и кеш перехватывается корректно.

**Почему `findById()`, а не `getReferenceById()`:** `getReferenceById()` возвращает Hibernate-прокси без немедленной загрузки данных. При кешировании entity выходит за пределы Hibernate-сессии. Доступ к `.name()` на proxy вне транзакции вызвал бы `LazyInitializationException`. `findById()` загружает entity полностью — безопасно для хранения в кеше.

---

### Настройка пула соединений HikariCP

```yaml
# application.yml
spring.datasource.hikari:
  pool-name: BonusApiPool
  maximum-pool-size: 10     # (2 × CPU cores) + disk_count — рекомендация HikariCP для PostgreSQL
  minimum-idle: 5           # держать 5 «тёплых» соединений при низкой нагрузке
  connection-timeout: 3000  # 3s вместо дефолтных 30s — fail-fast для API
  idle-timeout: 600000      # 10 min — закрывать простаивающие соединения
  max-lifetime: 1800000     # 30 min — меньше типичного таймаута NAT / AWS RDS
  keepalive-time: 60000     # 1 min — SELECT 1 на idle-соединениях, предотвращает разрыв NAT
  auto-commit: false        # Spring @Transactional управляет коммитами явно
  connection-init-sql: "SET search_path TO bonus, public"
```

| Параметр | Значение | Обоснование |
|---------|----------|------------|
| `maximum-pool-size` | 10 | PostgreSQL тяжёлый по процессу (fork per connection). Формула HikariCP: `(2 × cores) + disk_count` |
| `connection-timeout` | 3s | Дефолт 30s неприемлем для API: быстрый fail-fast лучше зависшего запроса |
| `max-lifetime` | 30 min | Обязательно меньше `tcp_keepalives_idle` фаервола / RDS idle timeout (обычно 60 min) |
| `keepalive-time` | 1 min | Предотвращает разрыв TCP-соединения NAT-устройствами при простое пула |
| `auto-commit: false` | — | `@Transactional` управляет коммитами явно; auto-commit включён по умолчанию в HikariCP |

---

### Interface Projection для getBalance

**Проблема:** метод `getBalance()` изначально загружал полный entity `Card` (все столбцы, включая lazy-связь `client`) только ради двух полей — `number` и `balance`.

**Решение:** interface projection `CardBalanceDto`:

```java
// CardBalanceDto.java
public interface CardBalanceDto {
    String getNumber();
    Long getBalance();
}
```

```java
// CardRepository.java
@Query("SELECT c.number AS number, c.balance AS balance FROM Card c WHERE c.number = :number")
Optional<CardBalanceDto> findBalanceByNumber(@Param("number") String number);
```

Генерируемый SQL: `SELECT number, balance FROM bonus.card WHERE number = ?` — index-only scan на UNIQUE-индексе вместо `SELECT *`.

**Почему явный `@Query` с алиасами:** `Card` использует `@Accessors(fluent = true)` — Lombok генерирует `number()` и `balance()` вместо стандартных `getNumber()` / `getBalance()`. Spring Data маппит interface projection по именам getter-методов проекции (`getNumber` → алиас `number`). Без явного `@Query` с алиасами derived query не смог бы смапить поля из-за несовместимости fluent-аксессоров с механизмом проекций.

---

## Мониторинг

| URL | Описание |
|-----|----------|
| `GET /actuator/health` | Состояние приложения и подключения к БД |
| `GET /actuator/info` | Метаинформация о сервисе |

---

## Тестирование

Проект содержит два уровня тестов:

### Unit-тесты

```bash
./gradlew test
```

Покрывают бизнес-логику `BonusService`: сценарии начисления, списания, возврата (включая edge cases — повторный возврат, возврат возврата, недостаточный баланс), получения баланса, идемпотентность по `externalId`. Используют JUnit 5 + Mockito. Не требуют БД или Docker.

### Интеграционные тесты

```bash
./gradlew integrationTest
```

End-to-end тестирование через HTTP. Требуют запущенного Docker — Testcontainers автоматически поднимает PostgreSQL-контейнер. Написаны на Spock Framework (Groovy). Тегированы `@Tag("integration")` и исключены из дефолтного `./gradlew test`.
