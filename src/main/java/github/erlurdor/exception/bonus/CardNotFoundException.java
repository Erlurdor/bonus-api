package github.erlurdor.exception.bonus;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 14:54
 * <p>
 * Карта лояльности не найдена
 */
public class CardNotFoundException extends RuntimeException {
    public CardNotFoundException(String cardNumber) {
        super("Card not found: " + cardNumber);
    }
}
