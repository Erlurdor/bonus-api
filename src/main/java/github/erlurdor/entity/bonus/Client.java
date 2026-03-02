package github.erlurdor.entity.bonus;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDate;
import java.util.Objects;

/**
 * @author Golovin Raphael, E-Mail: golovin.r@soft-logic.ru
 * <p>
 * Created on 04.03.2026 14:44
 */
@Entity
@Table(name = "client", schema = "bonus")

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Accessors(fluent = true)
public class Client {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "name", nullable = false, length = 32)
    String name;

    @Column(name = "surname", length = 32)
    String surname;

    @Column(name = "patronymic", length = 32)
    String patronymic;

    @Column(name = "birthday")
    LocalDate birthday;

    @Override
    public boolean equals(Object o) {
        return o instanceof Client that && Objects.equals(id(), that.id());
    }

    @Override
    public int hashCode() {
        return Objects.hash(id());
    }
}
