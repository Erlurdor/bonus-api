package github.erlurdor.entity.bonus;

import jakarta.persistence.*;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Objects;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 15:02
 */
@Entity
@Table(name = "operation_state", schema = "bonus")

@Data
@Accessors(fluent = true)
public class OperationState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer id;

    @Column(name = "name", nullable = false, length = 32)
    String name;

    @Override
    public boolean equals(Object o) {
        return o instanceof OperationState that && Objects.equals(id(), that.id());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id());
    }
}
