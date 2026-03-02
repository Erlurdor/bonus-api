package github.erlurdor.dto.bonus.response;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:13
 * <p>
 * Ошибка API
 */
public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String message,
        List<String> details
) {
}
