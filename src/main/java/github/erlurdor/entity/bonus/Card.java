package github.erlurdor.entity.bonus;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 02.03.2026 22:44
 */

@Entity
@Table(name = "card", schema = "bonus")

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
public class Card {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    Long id;

    @Column(name = "card_name", nullable = false, length = 32)
    String cardName;

    @Column(name = "date_create", nullable = false, insertable = false, updatable = false)
    OffsetDateTime dateCreate;

    @Column(name = "number", nullable = false, unique = true, length = 36)
    String number;

    @Builder.Default
    @Column(name = "balance", nullable = false)
    Long balance = 0L;

    @Version
    @Builder.Default
    @Column(name = "version", nullable = false)
    Long version = 0L;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_client", nullable = false)
    Client client;

    @Override
    public boolean equals(Object o) {
        return o instanceof Card that && Objects.equals(id(), that.id());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id());
    }
}
