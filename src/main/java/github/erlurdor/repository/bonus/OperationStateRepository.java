package github.erlurdor.repository.bonus;

import github.erlurdor.entity.bonus.OperationState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 15:56
 */
@Repository
public interface OperationStateRepository extends JpaRepository<OperationState, Integer> {
}
