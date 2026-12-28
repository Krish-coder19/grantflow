/*
 * ======================================================================
 * FILE: ApiError.java
 * The JSON shape of every error the API returns, e.g.
 * { "status":400, "error":"Bad Request", "message":"...", "details":["..."], "timestamp":"..." }
 * Built by GlobalExceptionHandler; the frontend reads message/details in api/client.js errorOf().
 * ======================================================================
 */
package in.lnmiit.grantflow.common.error;

import java.time.LocalDateTime;
import java.util.List;

/** JSON body returned for every error. */
public record ApiError(int status, String error, String message, List<String> details, LocalDateTime timestamp) {
}
