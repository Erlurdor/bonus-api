package github.erlurdor.exception.bonus;

import github.erlurdor.system.MaskingUtil;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 08.03.2026 23:12
 * <p>
 * Недостаточно бонусов на карте
 */
public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(String cardNumber, long currentBalance, long requestedAmount) {
        super("Insufficient balance for card %s. Current balance: %s, requested amount: %s"
                .formatted(MaskingUtil.maskCardNumber(cardNumber), currentBalance, requestedAmount));
    }
}
