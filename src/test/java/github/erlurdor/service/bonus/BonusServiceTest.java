package github.erlurdor.service.bonus;

import github.erlurdor.dto.bonus.dto.CardBalanceDto;
import github.erlurdor.dto.bonus.request.BonusOperationRequest;
import github.erlurdor.dto.bonus.response.BonusOperationResponse;
import github.erlurdor.entity.bonus.*;
import github.erlurdor.exception.bonus.*;
import github.erlurdor.mapper.bonus.BonusMapper;
import github.erlurdor.repository.bonus.CardRepository;
import github.erlurdor.repository.bonus.OperationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;

import static github.erlurdor.TestEnv.CARD_NUMBER;
import static github.erlurdor.TestEnv.EXTERNAL_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BonusServiceTest {

    @Mock
    CardRepository cardRepository;

    @Mock
    OperationRepository operationRepository;

    @Mock
    ReferenceDataService referenceDataService;

    @Spy
    BonusMapper bonusMapper = new BonusMapper();

    @InjectMocks
    BonusService bonusService;

    private Card testCard;
    private OperationType accrualType;
    private OperationType debitType;
    private OperationType reversalType;
    private OperationState activeState;
    private OperationState reversedState;

    @BeforeEach
    void setUp() {
        testCard = Card.builder()
                .id(1L)
                .cardName("Test Card")
                .number(CARD_NUMBER)
                .balance(1000L)
                .version(0L)
                .build();

        accrualType = new OperationType().id(OperationTypeEnum.ACCRUAL.id()).name("ACCRUAL");
        debitType = new OperationType().id(OperationTypeEnum.DEBIT.id()).name("DEBIT");
        reversalType = new OperationType().id(OperationTypeEnum.REVERSAL.id()).name("REVERSAL");
        activeState = new OperationState().id(OperationStateEnum.ACTIVE.id()).name("ACTIVE");
        reversedState = new OperationState().id(OperationStateEnum.REVERSED.id()).name("REVERSED");
    }

    private void mockReferenceData() {
        lenient().when(referenceDataService.getOperationType(OperationTypeEnum.ACCRUAL)).thenReturn(accrualType);
        lenient().when(referenceDataService.getOperationType(OperationTypeEnum.DEBIT)).thenReturn(debitType);
        lenient().when(referenceDataService.getOperationType(OperationTypeEnum.REVERSAL)).thenReturn(reversalType);
        lenient().when(referenceDataService.getOperationState(OperationStateEnum.ACTIVE)).thenReturn(activeState);
        lenient().when(referenceDataService.getOperationState(OperationStateEnum.REVERSED)).thenReturn(reversedState);
    }

    @Nested
    @DisplayName("Начисление бонусов (ACCRUAL)")
    class AccrualTests {

        @Test
        @DisplayName("Успешное начисление увеличивает баланс")
        void shouldAccrueBonusSuccessfully() {
            mockReferenceData();
            when(cardRepository.findByNumber(CARD_NUMBER)).thenReturn(Optional.of(testCard));
            when(operationRepository.findByExternalId(EXTERNAL_ID)).thenReturn(Optional.empty());
            when(cardRepository.save(any(Card.class))).thenReturn(testCard);
            when(operationRepository.save(any(Operation.class))).thenAnswer(inv -> {
                Operation op = inv.getArgument(0);
                op.id(1L);
                op.dateCreate(OffsetDateTime.now());
                return op;
            });

            BonusOperationResponse response = bonusService.createOperation(
                    new BonusOperationRequest(CARD_NUMBER, 500, EXTERNAL_ID, OperationTypeEnum.ACCRUAL));

            assertThat(response.newAmount()).isEqualTo(1500L);
            assertThat(response.amount()).isEqualTo(500L);
            assertThat(response.operationType()).isEqualTo("ACCRUAL");
        }

        @Test
        @DisplayName("Идемпотентность: повторный запрос возвращает существующий результат")
        void shouldReturnExistingOperationOnDuplicateExternalId() {
            Operation existingOp = Operation.builder()
                    .id(1L)
                    .externalId(EXTERNAL_ID)
                    .amount(500L)
                    .card(testCard)
                    .operationType(accrualType)
                    .operationState(activeState)
                    .dateCreate(OffsetDateTime.now())
                    .build();
            when(operationRepository.findByExternalId(EXTERNAL_ID)).thenReturn(Optional.of(existingOp));

            BonusOperationResponse response = bonusService.createOperation(
                    new BonusOperationRequest(CARD_NUMBER, 500, EXTERNAL_ID, OperationTypeEnum.ACCRUAL));

            assertThat(response.operationId()).isEqualTo(1L);
            verify(cardRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Списание бонусов (DEBIT)")
    class DebitTests {

        @Test
        @DisplayName("Успешное списание уменьшает баланс")
        void shouldDebitBonusSuccessfully() {
            mockReferenceData();
            when(cardRepository.findByNumber(CARD_NUMBER)).thenReturn(Optional.of(testCard));
            when(operationRepository.findByExternalId("ext-2")).thenReturn(Optional.empty());
            when(cardRepository.save(any(Card.class))).thenReturn(testCard);
            when(operationRepository.save(any(Operation.class))).thenAnswer(inv -> {
                Operation op = inv.getArgument(0);
                op.id(2L);
                op.dateCreate(OffsetDateTime.now());
                return op;
            });

            BonusOperationResponse response = bonusService.createOperation(
                    new BonusOperationRequest(CARD_NUMBER, 300, "ext-2", OperationTypeEnum.DEBIT));

            assertThat(response.newAmount()).isEqualTo(700L);
            assertThat(response.amount()).isEqualTo(300L);
            assertThat(response.operationType()).isEqualTo("DEBIT");
        }

        @Test
        @DisplayName("Списание при недостаточном балансе выбрасывает исключение")
        void shouldThrowWhenInsufficientBalance() {
            mockReferenceData();
            when(cardRepository.findByNumber(CARD_NUMBER)).thenReturn(Optional.of(testCard));
            when(operationRepository.findByExternalId("ext-3")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bonusService.createOperation(
                    new BonusOperationRequest(CARD_NUMBER, 2000, "ext-3", OperationTypeEnum.DEBIT)))
                    .isInstanceOf(InsufficientBalanceException.class);
        }
    }

    @Nested
    @DisplayName("Возврат операции (REVERSAL)")
    class ReversalTests {

        @Test
        @DisplayName("Успешный возврат начисления уменьшает баланс")
        void shouldReverseAccrualSuccessfully() {
            mockReferenceData();
            Operation originalOp = Operation.builder()
                    .id(1L)
                    .externalId(EXTERNAL_ID)
                    .amount(500L)
                    .card(testCard)
                    .operationType(accrualType)
                    .operationState(activeState)
                    .dateCreate(OffsetDateTime.now())
                    .build();

            when(operationRepository.findById(1L)).thenReturn(Optional.of(originalOp));
            when(operationRepository.existsByOriginalOperation(originalOp)).thenReturn(false);
            when(cardRepository.save(any(Card.class))).thenReturn(testCard);
            when(operationRepository.save(any(Operation.class))).thenAnswer(inv -> {
                Operation op = inv.getArgument(0);
                if (op.id() == null) op.id(2L);
                op.dateCreate(OffsetDateTime.now());
                return op;
            });

            BonusOperationResponse response = bonusService.reverseOperation(1L);

            assertThat(response.newAmount()).isEqualTo(500L); // 1000 - 500
            assertThat(response.operationType()).isEqualTo("REVERSAL");
        }

        @Test
        @DisplayName("Успешный возврат списания увеличивает баланс")
        void shouldReverseDebitSuccessfully() {
            mockReferenceData();
            Operation originalOp = Operation.builder()
                    .id(1L)
                    .externalId(EXTERNAL_ID)
                    .amount(300L)
                    .card(testCard)
                    .operationType(debitType)
                    .operationState(activeState)
                    .dateCreate(OffsetDateTime.now())
                    .build();

            when(operationRepository.findById(1L)).thenReturn(Optional.of(originalOp));
            when(operationRepository.existsByOriginalOperation(originalOp)).thenReturn(false);
            when(cardRepository.save(any(Card.class))).thenReturn(testCard);
            when(operationRepository.save(any(Operation.class))).thenAnswer(inv -> {
                Operation op = inv.getArgument(0);
                if (op.id() == null) op.id(2L);
                op.dateCreate(OffsetDateTime.now());
                return op;
            });

            BonusOperationResponse response = bonusService.reverseOperation(1L);

            assertThat(response.newAmount()).isEqualTo(1300L); // 1000 + 300
            assertThat(response.operationType()).isEqualTo("REVERSAL");
        }

        @Test
        @DisplayName("Возврат возврата запрещён")
        void shouldNotAllowReversalOfReversal() {
            Operation reversalOp = Operation.builder()
                    .id(1L)
                    .amount(500L)
                    .card(testCard)
                    .operationType(reversalType)
                    .operationState(activeState)
                    .build();

            when(operationRepository.findById(1L)).thenReturn(Optional.of(reversalOp));

            assertThatThrownBy(() -> bonusService.reverseOperation(1L))
                    .isInstanceOf(InvalidReversalException.class);
        }

        @Test
        @DisplayName("Повторный возврат уже возвращённой операции запрещён")
        void shouldNotAllowDoubleReversal() {
            Operation originalOp = Operation.builder()
                    .id(1L)
                    .amount(500L)
                    .card(testCard)
                    .operationType(accrualType)
                    .operationState(reversedState)
                    .build();

            when(operationRepository.findById(1L)).thenReturn(Optional.of(originalOp));

            assertThatThrownBy(() -> bonusService.reverseOperation(1L))
                    .isInstanceOf(OperationAlreadyReversedException.class);
        }

        @Test
        @DisplayName("Возврат несуществующей операции выбрасывает исключение")
        void shouldThrowWhenOperationNotFound() {
            when(operationRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bonusService.reverseOperation(999L))
                    .isInstanceOf(OperationNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("Баланс и карты")
    class BalanceTests {

        @Test
        @DisplayName("Получение баланса по номеру карты")
        void shouldReturnBalance() {
            CardBalanceDto projection = mock(CardBalanceDto.class);
            when(projection.getNumber()).thenReturn(CARD_NUMBER);
            when(projection.getBalance()).thenReturn(1000L);
            when(cardRepository.findBalanceByNumber(CARD_NUMBER)).thenReturn(Optional.of(projection));

            var response = bonusService.getBalance(CARD_NUMBER);

            assertThat(response.balance()).isEqualTo(1000L);
            assertThat(response.cardNumber()).isEqualTo(CARD_NUMBER);
        }

        @Test
        @DisplayName("Запрос баланса несуществующей карты выбрасывает исключение")
        void shouldThrowWhenCardNotFound() {
            when(cardRepository.findBalanceByNumber("UNKNOWN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> bonusService.getBalance("UNKNOWN"))
                    .isInstanceOf(CardNotFoundException.class);
        }
    }
}
