package github.erlurdor.security.dto;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Ответ с Bearer токеном
 */
public record AuthResponse(
        String token,
        String role,
        long expiresInMs
) {
}
