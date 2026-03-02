package github.erlurdor.entity.bonus;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 15:00
 */

@Entity
@Table(name = "operations", schema = "bonus")

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
public class Operation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "external_id", length = 64)
    String externalId;

    @CreationTimestamp
    @Column(name = "date_create", nullable = false, updatable = false)
    OffsetDateTime dateCreate;

    /**
     * Сумма операции — всегда положительная (CHECK amount > 0).
     * Направление изменения баланса определяется через {@link OperationType}.
     */
    @Column(name = "amount", nullable = false)
    Long amount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_operation_type", nullable = false)
    OperationType operationType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_operation_state", nullable = false)
    OperationState operationState;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_card", nullable = false)
    Card card;

    /**
     * Ссылка на исходную операцию. Заполняется только для операций типа REVERSAL.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_operation")
    Operation originalOperation;

    @Override
    public boolean equals(Object o) {
        return o instanceof Operation that && Objects.equals(id(), that.id());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id());
    }
}
