/*
 * ======================================================================
 * FILE: GlobalExceptionHandler.java
 * Catches exceptions thrown anywhere in a controller/service and converts them into a
 * clean JSON ApiError with the right HTTP status (NFR-009 understandable errors),
 * so the user never sees a Java stack trace.
 * @RestControllerAdvice = applies to every @RestController.
 * ======================================================================
 */
package in.lnmiit.grantflow.common.error;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.List;

/** Central error handler for the whole REST API. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Our own BusinessException: uses the status, message and details it carries. */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> business(BusinessException ex) {
        return build(ex.getStatus(), ex.getMessage(), ex.getDetails());
    }

    /** @Valid failed on a request body (e.g. @NotBlank title empty): 400 with one line per field. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Please correct the highlighted fields.", details);
    }

    /** Validation failed on a path/query parameter: 400 with one line per violation. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> constraint(ConstraintViolationException ex) {
        List<String> details = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "Please correct the highlighted fields.", details);
    }

    /** Malformed JSON or a value of the wrong type (e.g. text where a number is expected): 400. */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> unreadable(Exception ex) {
        return build(HttpStatus.BAD_REQUEST, "The request could not be read. Check the values entered.", List.of());
    }

    /** @PreAuthorize role check failed: 403. */
    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    public ResponseEntity<ApiError> denied(Exception ex) {
        return build(HttpStatus.FORBIDDEN, "You do not have permission to perform this action.", List.of());
    }

    /** Uploaded file bigger than spring.servlet.multipart.max-file-size (10 MB): 400. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> tooLarge(MaxUploadSizeExceededException ex) {
        return build(HttpStatus.BAD_REQUEST, "The file is too large. Maximum size is 10 MB.", List.of());
    }

    /** Any other error (bug): logged with its stack trace, user gets a generic 500 message. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.", List.of());
    }

    /** Helper that builds the ResponseEntity with an ApiError body. */
    private ResponseEntity<ApiError> build(HttpStatus status, String message, List<String> details) {
        return ResponseEntity.status(status)
                .body(new ApiError(status.value(), status.getReasonPhrase(), message, details, LocalDateTime.now()));
    }
}
