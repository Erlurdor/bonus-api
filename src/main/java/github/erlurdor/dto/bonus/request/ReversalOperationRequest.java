package github.erlurdor.dto.bonus.request;

import jakarta.validation.constraints.Min;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:10
 * <p>
 * Запрос на возврат операции
 */
public record ReversalOperationRequest(
        @Min(value = 1, message = "Operation id must be greater than 0")
        long operationId
) {
}
