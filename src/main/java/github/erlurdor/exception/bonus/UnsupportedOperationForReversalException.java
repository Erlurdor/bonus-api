package github.erlurdor.exception.bonus;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026 13:28
 */
@ResponseStatus(HttpStatus.BAD_REQUEST)
public class UnsupportedOperationForReversalException extends RuntimeException {
    public UnsupportedOperationForReversalException(long operationId) {
        super("Unsupported operation for reversal: " + operationId);
    }
}
