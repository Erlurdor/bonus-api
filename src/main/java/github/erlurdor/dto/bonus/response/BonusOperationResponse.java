package github.erlurdor.dto.bonus.response;

import java.time.OffsetDateTime;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 02.03.2026 22:34
 */
public record BonusOperationResponse(
        Long operationId,
        String cardNumber,
        long amount,
        long newAmount,
        String operationType,
        String operationState,
        OffsetDateTime dateCreate
) {
}
