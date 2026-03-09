package github.erlurdor.security.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Запрос на получение Bearer токена
 */
public record AuthRequest(
        @NotBlank(message = "API key is required")
        String apiKey
) {
}
