package github.erlurdor.controller.bonus;

import github.erlurdor.dto.bonus.request.BonusOperationRequest;
import github.erlurdor.dto.bonus.response.BalanceResponse;
import github.erlurdor.dto.bonus.response.BonusOperationResponse;
import github.erlurdor.dto.bonus.response.ErrorResponse;
import github.erlurdor.dto.bonus.response.OperationHistoryPageResponse;
import github.erlurdor.entity.bonus.OperationTypeEnum;
import github.erlurdor.security.dto.AuthResponse;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@Tag("integration")
@FieldDefaults(level = AccessLevel.PRIVATE)
class BonusControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    TestRestTemplate restTemplate;

    private static final String BASE_URL = "/api/bonus";
    private static final String AUTH_URL = "/api/auth/token";
    private static final String CARD_NUMBER = "TEST-CARD-001";

    String writeToken;
    String readToken;

    @BeforeAll
    void setUp(@Autowired javax.sql.DataSource dataSource) throws Exception {
        // Вставка тестовых данных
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

        // Получение токенов
        writeToken = obtainToken("test-write-key");
        readToken = obtainToken("test-read-key");
    }

    private String obtainToken(String apiKey) {
        var body = Map.of("apiKey", apiKey);
        ResponseEntity<AuthResponse> response = restTemplate.postForEntity(AUTH_URL, body, AuthResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        return response.getBody().token();
    }

    private <T> HttpEntity<T> withWriteAuth(T body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(writeToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    private HttpEntity<Void> withReadAuth() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(readToken);
        return new HttpEntity<>(headers);
    }

    private HttpEntity<Void> withWriteAuth() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(writeToken);
        return new HttpEntity<>(headers);
    }


    // Тесты аутентификации и авторизации

    @Test
    @Order(1)
    @DisplayName("POST /api/auth/token — невалидный API-ключ возвращает 401")
    void shouldReturn401ForInvalidApiKey() {
        var body = Map.of("apiKey", "invalid-key");
        ResponseEntity<ErrorResponse> response = restTemplate.postForEntity(AUTH_URL, body, ErrorResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Order(2)
    @DisplayName("GET /balance без токена возвращает 401")
    void shouldReturn401WithoutToken() {
        ResponseEntity<ErrorResponse> response = restTemplate.getForEntity(
                BASE_URL + "/" + CARD_NUMBER + "/balance", ErrorResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @Order(3)
    @DisplayName("POST /operations с READ токеном возвращает 403")
    void shouldReturn403WhenReadRoleTriesWrite() {
        var request = new BonusOperationRequest(CARD_NUMBER, 100, "forbidden-1", OperationTypeEnum.ACCRUAL);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(readToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                BASE_URL + "/operations", HttpMethod.POST, new HttpEntity<>(request, headers), ErrorResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @Order(4)
    @DisplayName("GET /balance с WRITE токеном — WRITE включает READ")
    void shouldAllowWriteRoleToRead() {
        ResponseEntity<BalanceResponse> response = restTemplate.exchange(
                BASE_URL + "/" + CARD_NUMBER + "/balance", HttpMethod.GET, withWriteAuth(), BalanceResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }


    // Основные бизнес-тесты

    @Test
    @Order(10)
    @DisplayName("POST /operations — начисление 500 бонусов")
    void shouldAccrueBonuses() {
        var request = new BonusOperationRequest(CARD_NUMBER, 500, "accrual-1", OperationTypeEnum.ACCRUAL);

        ResponseEntity<BonusOperationResponse> response = restTemplate.exchange(
                BASE_URL + "/operations", HttpMethod.POST, withWriteAuth(request), BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().newAmount()).isEqualTo(500L);
        assertThat(response.getBody().operationType()).isEqualTo("ACCRUAL");
    }

    @Test
    @Order(11)
    @DisplayName("POST /operations — идемпотентность (повторное начисление)")
    void shouldBeIdempotent() {
        var request = new BonusOperationRequest(CARD_NUMBER, 500, "accrual-1", OperationTypeEnum.ACCRUAL);

        ResponseEntity<BonusOperationResponse> response = restTemplate.exchange(
                BASE_URL + "/operations", HttpMethod.POST, withWriteAuth(request), BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        // Баланс не изменился, вернулся результат первой операции
        assertThat(response.getBody().newAmount()).isEqualTo(500L);
    }

    @Test
    @Order(12)
    @DisplayName("POST /operations — списание 200 бонусов")
    void shouldDebitBonuses() {
        var request = new BonusOperationRequest(CARD_NUMBER, 200, "debit-1", OperationTypeEnum.DEBIT);

        ResponseEntity<BonusOperationResponse> response = restTemplate.exchange(
                BASE_URL + "/operations", HttpMethod.POST, withWriteAuth(request), BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().newAmount()).isEqualTo(300L);
        assertThat(response.getBody().operationType()).isEqualTo("DEBIT");
    }

    @Test
    @Order(13)
    @DisplayName("POST /operations — списание больше баланса возвращает 400")
    void shouldRejectInsufficientBalance() {
        var request = new BonusOperationRequest(CARD_NUMBER, 9999, "debit-fail", OperationTypeEnum.DEBIT);

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                BASE_URL + "/operations", HttpMethod.POST, withWriteAuth(request), ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(14)
    @DisplayName("GET /{cardNumber}/balance — проверка баланса")
    void shouldReturnBalance() {
        ResponseEntity<BalanceResponse> response = restTemplate.exchange(
                BASE_URL + "/" + CARD_NUMBER + "/balance", HttpMethod.GET, withReadAuth(), BalanceResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().balance()).isEqualTo(300L);
    }

    @Test
    @Order(15)
    @DisplayName("GET /{cardNumber}/history — проверка истории операций")
    void shouldReturnHistory() {
        ResponseEntity<OperationHistoryPageResponse> response = restTemplate.exchange(
                BASE_URL + "/" + CARD_NUMBER + "/history", HttpMethod.GET, withReadAuth(), OperationHistoryPageResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().totalElements()).isEqualTo(2L); // accrual + debit
        assertThat(response.getBody().content()).hasSize(2);
    }

    @Test
    @Order(16)
    @DisplayName("POST /operations/{id}/reversal — возврат списания")
    void shouldReverseDebit() {
        // Сначала получим id операции списания из истории
        ResponseEntity<OperationHistoryPageResponse> history = restTemplate.exchange(
                BASE_URL + "/" + CARD_NUMBER + "/history", HttpMethod.GET, withWriteAuth(), OperationHistoryPageResponse.class);

        Long debitOperationId = history.getBody().content().stream()
                .filter(op -> "DEBIT" .equals(op.operationType()))
                .findFirst()
                .map(BonusOperationResponse::operationId)
                .orElseThrow();

        ResponseEntity<BonusOperationResponse> response = restTemplate.exchange(
                BASE_URL + "/operations/" + debitOperationId + "/reversal",
                HttpMethod.POST, withWriteAuth(null), BonusOperationResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().newAmount()).isEqualTo(500L); // 300 + 200 обратно
        assertThat(response.getBody().operationType()).isEqualTo("REVERSAL");
    }

    @Test
    @Order(17)
    @DisplayName("POST /operations/{id}/reversal — повторный возврат запрещён (400)")
    void shouldRejectDoubleReversal() {
        ResponseEntity<OperationHistoryPageResponse> history = restTemplate.exchange(
                BASE_URL + "/" + CARD_NUMBER + "/history", HttpMethod.GET, withWriteAuth(), OperationHistoryPageResponse.class);

        Long debitOperationId = history.getBody().content().stream()
                .filter(op -> "DEBIT" .equals(op.operationType()))
                .findFirst()
                .map(BonusOperationResponse::operationId)
                .orElseThrow();

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                BASE_URL + "/operations/" + debitOperationId + "/reversal",
                HttpMethod.POST, withWriteAuth(null), ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @Order(18)
    @DisplayName("GET /balance — несуществующая карта возвращает 404")
    void shouldReturn404ForUnknownCard() {
        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                BASE_URL + "/UNKNOWN-CARD/balance", HttpMethod.GET, withReadAuth(), ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    @Order(19)
    @DisplayName("POST /operations — невалидный запрос возвращает 400")
    void shouldRejectInvalidRequest() {
        var request = new BonusOperationRequest("", 0, "", null);

        ResponseEntity<ErrorResponse> response = restTemplate.exchange(
                BASE_URL + "/operations", HttpMethod.POST, withWriteAuth(request), ErrorResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
