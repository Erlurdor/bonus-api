package github.erlurdor.service.bonus;

import github.erlurdor.dto.bonus.request.BonusOperationRequest;
import github.erlurdor.dto.bonus.response.BalanceResponse;
import github.erlurdor.dto.bonus.response.BonusOperationResponse;
import github.erlurdor.dto.bonus.response.OperationHistoryPageResponse;
import github.erlurdor.entity.bonus.*;
import github.erlurdor.exception.bonus.*;
import github.erlurdor.mapper.bonus.BonusMapper;
import github.erlurdor.system.MaskingUtil;
import github.erlurdor.repository.bonus.CardRepository;
import github.erlurdor.repository.bonus.OperationRepository;
import github.erlurdor.repository.bonus.OperationStateRepository;
import github.erlurdor.repository.bonus.OperationTypeRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 02.03.2026 22:22
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BonusService {
    CardRepository cardRepository;
    OperationRepository operationRepository;
    OperationTypeRepository operationTypeRepository;
    OperationStateRepository operationStateRepository;
    BonusMapper bonusMapper;

    @Transactional
    public BonusOperationResponse createOperation(BonusOperationRequest request) {
        return switch (request.type()) {
            case ACCRUAL, DEBIT -> changeBonus(
                    request.cardNumber(),
                    request.amount(),
                    request.externalId(),
                    request.type());
            default -> throw new UnsupportedOperationException("Unsupported operation type: " + request.type().name());
        };
    }

    @Transactional
    @Retryable(retryFor = ObjectOptimisticLockingFailureException.class, backoff = @Backoff(delay = 100))
    public BonusOperationResponse changeBonus(String cardNumber, long amount, String externalId, OperationTypeEnum operationType) {
        log.info("Start changing bonus: [card_number='{}', amount='{}', external_id='{}', operation_type='{}']",
                MaskingUtil.maskCardNumber(cardNumber), amount, externalId, operationType);

        BonusOperationResponse isOperationExist = checkAlreadyExistOperation(externalId);
        if (isOperationExist != null) {
            log.info("Operation already exists: [external_id='{}']", externalId);
            return isOperationExist;
        }

        Card card = findCard(cardNumber);
        long balanceDelta = operationType == OperationTypeEnum.DEBIT ? -amount : amount;
        changeBalance(card, balanceDelta);

        Operation operation = saveOperation(card, externalId, amount, operationType);

        log.info("End changing bonus: [card_number='{}', amount='{}', external_id='{}', operation_type='{}']",
                MaskingUtil.maskCardNumber(cardNumber), externalId, amount, operationType);
        return bonusMapper.toOperationResponse(operation, card);
    }

    /**
     * Проверяет идемпотентность: если операция с данным externalId уже существует,
     * возвращает её результат вместо повторного выполнения.
     *
     * @return Результат существующей операции, или null - если операция новая
     */
    @Nullable
    private BonusOperationResponse checkAlreadyExistOperation(String externalId) {
        return operationRepository.findByExternalId(externalId)
                .map(existing -> bonusMapper.toOperationResponse(existing, existing.card()))
                .orElse(null);
    }

    /**
     * Возврат ранее выполненной операции
     */
    @Transactional
    @Retryable(retryFor = ObjectOptimisticLockingFailureException.class, backoff = @Backoff(delay = 100))
    public BonusOperationResponse reverseOperation(long operationId) {
        log.info("Start reversing operation: [operation_id='{}']", operationId);

        Operation originalOperation = operationRepository.findById(operationId)
                .orElseThrow(() -> new OperationNotFoundException(operationId));

        validateReversal(originalOperation);

        Card card = originalOperation.card();
        long balanceDelta = getReversalBalanceDelta(originalOperation);
        changeBalance(card, balanceDelta);

        originalOperation.operationState(getOperationState(OperationStateEnum.REVERSED));
        operationRepository.save(originalOperation);

        // На самом деле тут можно попробовать передавать external id, как и при зачислении бонусов
        // Но будем считать, что операция будет инициирована только в ручную из админки, и там не будет внешнего id
        String reversalExternalId = "REV-" + originalOperation.externalId();
        Operation reversalOperation = saveOperation(card, reversalExternalId, originalOperation.amount(), OperationTypeEnum.REVERSAL, originalOperation);

        log.info("End reversing operation: [operation_id='{}']", operationId);
        return bonusMapper.toOperationResponse(reversalOperation, card);
    }

    /**
     * Возвращает дельту для изменения баланса при возврате
     * <p>
     * ACCRUAL -> Снимаем ранее начисленные бонусы (отрицательная дельта)
     * <p>
     * DEBIT -> Возвращаем ранее списанные бонусы (положительная дельта)
     */
    private long getReversalBalanceDelta(Operation operation) throws UnsupportedOperationForReversalException {
        int operationTypeId = operation.operationType().id();

        if (operationTypeId == OperationTypeEnum.ACCRUAL.id()) {
            return -operation.amount();
        }

        if (operationTypeId == OperationTypeEnum.DEBIT.id()) {
            return operation.amount();
        }

        throw new UnsupportedOperationForReversalException(operation.id());
    }

    /**
     * Получить баланс карты
     */
    @Transactional(readOnly = true)
    public BalanceResponse getBalance(String cardNumber) {
        Card card = findCard(cardNumber);
        return new BalanceResponse(card.number(), card.balance());
    }

    /**
     * Получить историю операций по карте
     */
    @Transactional(readOnly = true)
    public OperationHistoryPageResponse getHistory(String cardNumber, int page, int size) {
        Card card = findCard(cardNumber);
        Pageable pageable = PageRequest.of(page, size);

        Page<Operation> operationPage = operationRepository.findByCardOrderByDateCreateDesc(card, pageable);
        return bonusMapper.toHistoryPageResponse(operationPage, card);
    }

    private void validateReversal(Operation originalOperation)
            throws InvalidReversalException, OperationAlreadyReversedException {

        // Нельзя вернуть операцию возврата
        if (OperationTypeEnum.REVERSAL.id() == originalOperation.operationType().id()) {
            throw new InvalidReversalException(originalOperation.id());
        }

        // Уже возвращенную операцию нельзя заново вернуть
        if (OperationStateEnum.REVERSED.id() == originalOperation.operationState().id()) {
            throw new OperationAlreadyReversedException(originalOperation.id());
        }

        if (operationRepository.existsByOriginalOperation(originalOperation)) {
            throw new OperationAlreadyReversedException(originalOperation.id());
        }
    }

    private void changeBalance(Card card, long amount) {
        long newBalance = card.balance() + amount;
        if (newBalance < 0) {
            throw new InsufficientBalanceException(card.number(), card.balance(), amount);
        }

        card.balance(newBalance);
        cardRepository.save(card);
        log.info("New balance for card: [card_number='{}', new_balance='{}']", MaskingUtil.maskCardNumber(card.number()), newBalance);
    }

    private Card findCard(String cardNumber) {
        log.info("Start find card by number: [card_number='{}']", MaskingUtil.maskCardNumber(cardNumber));
        return cardRepository.findByNumber(cardNumber)
                .orElseThrow(() -> new CardNotFoundException(cardNumber));
    }

    private Operation saveOperation(Card card, String externalId, long amount, OperationTypeEnum operationType) {
        return saveOperation(card, externalId, amount, operationType, null);
    }

    private Operation saveOperation(Card card, String externalId, long amount, OperationTypeEnum operationType, Operation originalOperation) {
        log.info(
                "Start save operation: [card_number='{}', amount='{}', operation_type='{}', original_operation_id='{}']",
                MaskingUtil.maskCardNumber(card.number()),
                amount,
                operationType.name(),
                originalOperation != null ? originalOperation.id() : null
        );

        Operation operation = Operation.builder()
                .externalId(externalId)
                .card(card)
                .amount(amount)
                .operationType(getOperationType(operationType))
                .operationState(getOperationState(OperationStateEnum.ACTIVE))
                .originalOperation(originalOperation)
                .build();

        return operationRepository.save(operation);
    }

    private OperationType getOperationType(OperationTypeEnum operationType) {
        return operationTypeRepository.getReferenceById(operationType.id());
    }

    private OperationState getOperationState(OperationStateEnum operationState) {
        return operationStateRepository.getReferenceById(operationState.id());
    }
}
