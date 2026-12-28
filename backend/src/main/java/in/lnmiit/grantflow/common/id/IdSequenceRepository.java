/*
 * ======================================================================
 * FILE: IdSequenceRepository.java
 * Spring Data repository for IdSequence. lockByName() runs
 * "SELECT ... FOR UPDATE" so the counter row stays locked until the transaction ends.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.id;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** Data access for the ID counters. */
public interface IdSequenceRepository extends JpaRepository<IdSequence, String> {

    /** Loads the counter row for a prefix and locks it (pessimistic write lock). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from IdSequence s where s.name = :name")
    Optional<IdSequence> lockByName(@Param("name") String name);
}
