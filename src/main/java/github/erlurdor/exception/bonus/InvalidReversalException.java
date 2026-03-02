package github.erlurdor.exception.bonus;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:13
 * <p>
 * Некорректная операция возврата
 */
public class InvalidReversalException extends RuntimeException {
    public InvalidReversalException(Long operationId) {
        super("Invalid reversal for operation %s: Reversal operation cannot be reversed".formatted(operationId));
    }
}
