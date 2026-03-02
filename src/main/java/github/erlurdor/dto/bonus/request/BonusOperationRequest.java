package github.erlurdor.dto.bonus.request;

import github.erlurdor.entity.bonus.OperationType;
import github.erlurdor.entity.bonus.OperationTypeEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 02.03.2026 22:38
 */
public record BonusOperationRequest(
        @NotBlank(message = "Card number is required")
        String cardNumber,

        @Min(value = 1, message = "Amount must be greater than 0")
        long amount,

        @NotBlank(message = "External id is required")
        String externalId,

        @NotNull(message = "Operation type is required")
        OperationTypeEnum type
) {
}