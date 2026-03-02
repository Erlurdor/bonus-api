package github.erlurdor.dto.bonus.response;

import java.util.List;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:31
 * <p>
 * Пагинированная история операций
 */
public record OperationHistoryPageResponse(
        List<BonusOperationResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
}
