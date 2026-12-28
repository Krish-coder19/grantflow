/*
 * ======================================================================
 * FILE: IdGenerator.java
 * Generates readable, unique business IDs like "APP-2026-0001", "U-0007", "DEC-0003".
 * Each prefix has a counter row in the id_sequence table (IdSequence). The row is read
 * with a PESSIMISTIC_WRITE lock, so two requests at the same time can never get the same ID.
 * To change an ID format, change the arguments where next(...) is called
 * (e.g. ApplicationService.create uses next("APP", true, 4)).
 * ======================================================================
 */
package in.lnmiit.grantflow.common.id;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

/**
 * Generates the String identifiers used throughout the A4 class model
 * (userId "U-1021", applicationId "APP-2026-0042", callId "GC-2026-01", ...).
 */
@Service
@RequiredArgsConstructor
public class IdGenerator {

    private final IdSequenceRepository repository;

    /** e.g. next("APP", true, 4) -> "APP-2026-0001". */
    @Transactional
    public String next(String prefix, boolean withYear, int digits) {
        String key = withYear ? prefix + "-" + Year.now().getValue() : prefix;
        IdSequence seq = repository.lockByName(key)
                .orElseGet(() -> repository.save(new IdSequence(key, 1)));
        long value = seq.getNextValue();
        seq.setNextValue(value + 1);
        return key + "-" + String.format("%0" + digits + "d", value);
    }

    /** Short form: no year, 4 digits, e.g. next("DEC") -> "DEC-0001". */
    public String next(String prefix) {
        return next(prefix, false, 4);
    }
}
