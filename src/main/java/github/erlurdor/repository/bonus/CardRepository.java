package github.erlurdor.repository.bonus;

import github.erlurdor.dto.bonus.dto.CardBalanceDto;
import github.erlurdor.entity.bonus.Card;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 14:51
 */
@Repository
public interface CardRepository extends JpaRepository<Card, Long> {
    Optional<Card> findByNumber(String number);

    // Dto для getBalance: загружает только number и balance вместо полного Card entity.
    // Явный @Query с алиасами обязателен: Card использует @Accessors(fluent = true),
    // поэтому стандартный derived query не сможет смапить поля на getNumber()/getBalance()
    // интерфейса проекции — маппинг идёт по именам алиасов в SELECT.
    // Можно конечно убрать Accessors, но у нас все в нем, так что делаем отдельный dto объект
    @Query("SELECT c.number AS number, c.balance AS balance FROM Card c WHERE c.number = :number")
    Optional<CardBalanceDto> findBalanceByNumber(@Param("number") String number);
}