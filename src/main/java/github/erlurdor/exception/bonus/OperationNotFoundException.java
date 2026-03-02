package github.erlurdor.exception.bonus;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:11
 * <p>
 * Операция не найдена
 */
public class OperationNotFoundException extends RuntimeException {
    public OperationNotFoundException(Long operationId) {
        super("Operation not found: " + operationId);
    }
}
