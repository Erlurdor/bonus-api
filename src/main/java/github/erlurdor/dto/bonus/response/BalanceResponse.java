package github.erlurdor.dto.bonus.response;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:11
 * <p>
 * Текущий баланс карты
 */
public record BalanceResponse(
        String cardNumber,
        long balance
) {
}