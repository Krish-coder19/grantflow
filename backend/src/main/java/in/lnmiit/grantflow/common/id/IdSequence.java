/*
 * ======================================================================
 * FILE: IdSequence.java
 * JPA entity for the id_sequence table: one row per ID prefix ("APP-2026", "U", "DEC"...)
 * holding the next number to hand out. Used only by IdGenerator.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.id;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Counter row used to generate readable business IDs such as "APP-2026-0042" (infrastructure, not a domain class). */
@Entity
@Table(name = "id_sequence")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IdSequence {
    @Id
    private String name;
    private long nextValue;
}
