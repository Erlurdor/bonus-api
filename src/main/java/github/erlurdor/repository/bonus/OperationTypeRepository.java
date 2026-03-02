package github.erlurdor.repository.bonus;

import github.erlurdor.entity.bonus.OperationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 15:54
 */
@Repository
public interface OperationTypeRepository extends JpaRepository<OperationType, Integer> {
}
