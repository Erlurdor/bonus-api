package github.erlurdor.dto.bonus.dto;

/**
 * Объект для запроса баланса карты.
 * <p>
 * Позволяет загружать только два столбца (number, balance) вместо полного
 * entity Card, что даёт index-only scan на индексе UNIQUE (number).
 * <p>
 * Имена методов (getNumber, getBalance) совпадают с алиасами SELECT-клаузы
 * в CardRepository.findBalanceByNumber — это обязательно, так как Card использует
 * @Accessors(fluent = true) и не имеет стандартных get-методов.
 */
public interface CardBalanceDto {
    String getNumber();
    Long getBalance();
}
