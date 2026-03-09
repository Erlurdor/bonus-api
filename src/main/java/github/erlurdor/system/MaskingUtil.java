package github.erlurdor.system;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 09.03.2026
 * <p>
 * Утилита для маскирования чувствительных данных
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MaskingUtil {

    /**
     * Маскирует номер карты: отображает первые 4 и последние 4 символа,
     * остальное заменяется звёздочками.
     * <p>
     * Примеры:
     * <ul>
     *   <li>"1234567890123456" -> "1234********3456"</li>
     *   <li>"TEST-CARD-001" -> "TEST*****-001"</li>
     * </ul>
     *
     * @param cardNumber Номер карты
     * @return Замаскированный номер или исходное значение, если длина ≤ 8
     */
    public static String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() <= 8) {
            return cardNumber;
        }

        int visiblePrefix = 4;
        int visibleSuffix = 4;
        int maskedLength = cardNumber.length() - visiblePrefix - visibleSuffix;

        return cardNumber.substring(0, visiblePrefix)
                + "*".repeat(maskedLength)
                + cardNumber.substring(cardNumber.length() - visibleSuffix);
    }
}
