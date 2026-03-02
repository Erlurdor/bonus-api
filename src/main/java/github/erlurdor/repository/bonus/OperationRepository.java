package github.erlurdor.repository.bonus;

import github.erlurdor.entity.bonus.Card;
import github.erlurdor.entity.bonus.Operation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 15:07
 */
@Repository
public interface OperationRepository extends JpaRepository<Operation, Long> {
    Page<Operation> findByCardOrderByDateCreateDesc(Card card, Pageable pageable);

    boolean existsByOriginalOperation(Operation originalOperation);

    Optional<Operation> findByExternalId(String externalId);
}