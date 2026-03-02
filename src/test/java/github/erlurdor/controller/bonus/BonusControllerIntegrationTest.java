package github.erlurdor.controller.bonus;

import github.erlurdor.dto.bonus.request.BonusOperationRequest;
import github.erlurdor.dto.bonus.response.BalanceResponse;
import github.erlurdor.dto.bonus.response.BonusOperationResponse;
import github.erlurdor.dto.bonus.response.ErrorResponse;
import github.erlurdor.dto.bonus.response.OperationHistoryPageResponse;
import github.erlurdor.entity.bonus.OperationTypeEnum;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Tag("integration")
class BonusControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test")
            .withInitScript("start.sql");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    TestRestTemplate restTemplate;

    private static final String BASE_URL = "/api/bonus";
    private static final String CARD_NUMBER = "TEST-CARD-001";

    /**
     * Вспомогательный метод: создаёт тестовую карту через SQL, если её нет.
     * В реальном проекте это было бы через отдельный admin-API или тестовые фикстуры.
     */
    @BeforeAll
    static void insertTestData(@Autowired javax.sql.DataSource dataSource) throws Exception {
        try (var conn = dataSource.getConnection(); var stmt = conn.createStatement()) {
            stmt.execute("""
                INSERT INTO bonus.client (id, name, surname) VALUES (1, 'Test', 'User')
                ON CONFLICT (id) DO NOTHING
            """);
            stmt.execute("""
                INSERT INTO bonus.card (id, card_name, number, balance, version, id_client)
                VALUES (1, 'Test Card', 'TEST-CARD-001', 0, 0, 1)
                ON CONFLICT (id) DO NOTHING
            """);
        }
    }

    @Test
    @Order(1)
    @DisplayName("POST /operations — начисление 500 бонусов")
    void shouldAccrueBonuses() {
        var request = new BonusOperationRequest(CARD_NUMBER, 500, "accrual-1", OperationTypeEnum.ACCRUAL);

        ResponseEntity<BonusOperationResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations", request, BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().newAmount()).isEqualTo(500L);
        assertThat(response.getBody().operationType()).isEqualTo("ACCRUAL");
    }

    @Test
    @Order(2)
    @DisplayName("POST /operations — идемпотентность (повторное начисление)")
    void shouldBeIdempotent() {
        var request = new BonusOperationRequest(CARD_NUMBER, 500, "accrual-1", OperationTypeEnum.ACCRUAL);

        ResponseEntity<BonusOperationResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations", request, BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        // Баланс не изменился, вернулся результат первой операции
        assertThat(response.getBody().newAmount()).isEqualTo(500L);
    }

    @Test
    @Order(3)
    @DisplayName("POST /operations — списание 200 бонусов")
    void shouldDebitBonuses() {
        var request = new BonusOperationRequest(CARD_NUMBER, 200, "debit-1", OperationTypeEnum.DEBIT);

        ResponseEntity<BonusOperationResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations", request, BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().newAmount()).isEqualTo(300L);
        assertThat(response.getBody().operationType()).isEqualTo("DEBIT");
    }

    @Test
    @Order(4)
    @DisplayName("POST /operations — списание больше баланса возвращает 400")
    void shouldRejectInsufficientBalance() {
        var request = new BonusOperationRequest(CARD_NUMBER, 9999, "debit-fail", OperationTypeEnum.DEBIT);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations", request, ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(5)
    @DisplayName("GET /{cardNumber}/balance — проверка баланса")
    void shouldReturnBalance() {
        ResponseEntity<BalanceResponse> response = restTemplate.getForEntity(
                BASE_URL + "/" + CARD_NUMBER + "/balance", BalanceResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().balance()).isEqualTo(300L);
    }

    @Test
    @Order(6)
    @DisplayName("GET /{cardNumber}/history — проверка истории операций")
    void shouldReturnHistory() {
        ResponseEntity<OperationHistoryPageResponse> response = restTemplate.getForEntity(
                BASE_URL + "/" + CARD_NUMBER + "/history", OperationHistoryPageResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().totalElements()).isEqualTo(2L); // accrual + debit
        assertThat(response.getBody().content()).hasSize(2);
    }

    @Test
    @Order(7)
    @DisplayName("POST /operations/{id}/reversal — возврат списания")
    void shouldReverseDebit() {
        // Сначала получим id операции списания из истории
        ResponseEntity<OperationHistoryPageResponse> history = restTemplate.getForEntity(
                BASE_URL + "/" + CARD_NUMBER + "/history", OperationHistoryPageResponse.class);

        Long debitOperationId = history.getBody().content().stream()
                .filter(op -> "DEBIT".equals(op.operationType()))
                .findFirst()
                .map(BonusOperationResponse::operationId)
                .orElseThrow();

        ResponseEntity<BonusOperationResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations/" + debitOperationId + "/reversal", null, BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().newAmount()).isEqualTo(500L); // 300 + 200 обратно
        assertThat(response.getBody().operationType()).isEqualTo("REVERSAL");
    }

    @Test
    @Order(8)
    @DisplayName("POST /operations/{id}/reversal — повторный возврат запрещён (400)")
    void shouldRejectDoubleReversal() {
        ResponseEntity<OperationHistoryPageResponse> history = restTemplate.getForEntity(
                BASE_URL + "/" + CARD_NUMBER + "/history", OperationHistoryPageResponse.class);

        Long debitOperationId = history.getBody().content().stream()
                .filter(op -> "DEBIT".equals(op.operationType()))
                .findFirst()
                .map(BonusOperationResponse::operationId)
                .orElseThrow();

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations/" + debitOperationId + "/reversal", null, ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(9)
    @DisplayName("GET /balance — несуществующая карта возвращает 404")
    void shouldReturn404ForUnknownCard() {
        ResponseEntity<ErrorResponse> response = restTemplate.getForEntity(
                BASE_URL + "/UNKNOWN-CARD/balance", ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @Order(10)
    @DisplayName("POST /operations — невалидный запрос возвращает 400")
    void shouldRejectInvalidRequest() {
        var request = new BonusOperationRequest("", 0, "", null);

        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(
                BASE_URL + "/operations", request, ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
