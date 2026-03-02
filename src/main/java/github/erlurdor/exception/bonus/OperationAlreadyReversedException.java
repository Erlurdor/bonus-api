package github.erlurdor.exception.bonus;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:13
 * <p>
 * Операция уже была возвращена
 */
public class OperationAlreadyReversedException extends RuntimeException {
    public OperationAlreadyReversedException(Long operationId) {
        super("Operation already reversed: " + operationId);
    }
}
