/*
 * ======================================================================
 * FILE: BusinessException.java
 * The single exception type used for business-rule failures in all services.
 * Throw it with a factory method (badRequest 400, forbidden 403, notFound 404,
 * conflict 409); GlobalExceptionHandler turns it into an ApiError response.
 * Example: throw BusinessException.badRequest("Amount too high.");
 * ======================================================================
 */
package in.lnmiit.grantflow.common.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Thrown whenever a business rule (BR-xxx), state-transition guard or access rule is violated.
 * The message is user-facing (NFR-009: understandable error messages).
 */
@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final List<String> details;

    /** Creates an exception with an HTTP status and a user-facing message (no extra details). */
    public BusinessException(HttpStatus status, String message) {
        this(status, message, List.of());
    }

    /** Creates an exception with a message plus a list of detail lines (e.g. each missing field). */
    public BusinessException(HttpStatus status, String message, List<String> details) {
        super(message);
        this.status = status;
        this.details = details;
    }

    /** HTTP 400 - the input breaks a rule (e.g. amount above the limit). */
    public static BusinessException badRequest(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }

    /** HTTP 400 with a list of details, e.g. all validation errors found before submission. */
    public static BusinessException badRequest(String message, List<String> details) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message, details);
    }

    /** HTTP 404 - "<what> <id> was not found." */
    public static BusinessException notFound(String what, String id) {
        return new BusinessException(HttpStatus.NOT_FOUND, what + " " + id + " was not found.");
    }

    /** HTTP 403 - the logged-in user may not do this (e.g. not the owner of the application). */
    public static BusinessException forbidden(String message) {
        return new BusinessException(HttpStatus.FORBIDDEN, message);
    }

    /** Illegal state transition (A5 state diagrams). */
    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }
}
