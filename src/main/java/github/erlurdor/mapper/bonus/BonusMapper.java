package github.erlurdor.mapper.bonus;

import github.erlurdor.dto.bonus.response.BonusOperationResponse;
import github.erlurdor.dto.bonus.response.OperationHistoryPageResponse;
import github.erlurdor.entity.bonus.Card;
import github.erlurdor.entity.bonus.Operation;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Маппер для преобразования сущностей бонусной системы в DTO
 */
@Component
public class BonusMapper {

    public BonusOperationResponse toOperationResponse(Operation operation, Card card) {
        return new BonusOperationResponse(
                operation.id(),
                card.number(),
                operation.amount(),
                card.balance(),
                operation.operationType().name(),
                operation.operationState().name(),
                operation.dateCreate()
        );
    }

    public OperationHistoryPageResponse toHistoryPageResponse(Page<Operation> operationPage, Card card) {
        return new OperationHistoryPageResponse(
                operationPage.getContent().stream()
                        .map(operation -> toOperationResponse(operation, card))
                        .toList(),
                operationPage.getNumber(),
                operationPage.getSize(),
                operationPage.getTotalElements(),
                operationPage.getTotalPages(),
                operationPage.isLast()
        );
    }
}
