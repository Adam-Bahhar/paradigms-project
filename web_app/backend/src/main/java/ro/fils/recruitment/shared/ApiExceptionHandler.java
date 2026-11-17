package ro.fils.recruitment.shared;

import org.springframework.dao.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class ApiExceptionHandler {

  @ExceptionHandler(Rules.Failure.class)
  ResponseEntity<?> business(Rules.Failure e) {
    return response(e.status, e.code, e.getMessage());
  }

  @ExceptionHandler({
    org.springframework.orm.ObjectOptimisticLockingFailureException.class,
    PessimisticLockingFailureException.class,
  })
  ResponseEntity<?> conflict(Exception e) {
    return response(
      409,
      "STALE_VERSION",
      "Record changed or busy. Reload and try again."
    );
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<?> integrity(DataIntegrityViolationException e) {
    if (
      e.getMostSpecificCause().getMessage().contains("uq_candidate_job")
    ) return response(
      409,
      "ALREADY_APPLIED",
      "You have already applied to this job"
    );
    return response(
      409,
      "CONFLICT",
      "Conflicting data. Reload and check your input."
    );
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  ResponseEntity<?> size(Exception e) {
    return response(413, "FILE_TOO_LARGE", "PDF must not exceed 5 MiB");
  }

  @ExceptionHandler({
    org.springframework.http.converter.HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
    org.springframework.web.multipart.support.MissingServletRequestPartException.class,
  })
  ResponseEntity<?> invalid(Exception e) {
    return response(400, "INVALID_INPUT", "Invalid request fields");
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<?> other(Exception e) {
    org.slf4j.LoggerFactory.getLogger(getClass()).error(
      "Request failed: {}",
      e.getClass().getSimpleName()
    );
    return response(
      500,
      "INTERNAL_ERROR",
      "The operation could not be completed. Reload to check its result."
    );
  }

  private ResponseEntity<?> response(int status, String code, String message) {
    return ResponseEntity.status(status).body(
      Rules.map(
        "code",
        code,
        "message",
        message,
        "fieldErrors",
        java.util.Map.of(),
        "timestamp",
        java.time.Instant.now()
      )
    );
  }
}
