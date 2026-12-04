package ro.fils.recruitment.shared;

import java.time.Instant;
import java.util.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class Errors {

  private ResponseEntity<?> response(
    int status,
    String code,
    String message,
    Map<String, String> fields
  ) {
    return ResponseEntity.status(status).body(
      Map.of(
        "code",
        code,
        "message",
        message,
        "fieldErrors",
        fields,
        "timestamp",
        Instant.now().toString()
      )
    );
  }

  @ExceptionHandler(ApiException.class)
  ResponseEntity<?> business(ApiException e) {
    return response(e.status, e.code, e.getMessage(), Map.of());
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<?> validation(MethodArgumentNotValidException e) {
    Map<String, String> f = new LinkedHashMap<>();
    e.getBindingResult()
      .getFieldErrors()
      .forEach(x -> f.putIfAbsent(x.getField(), x.getDefaultMessage()));
    return response(
      400,
      "VALIDATION",
      "Please correct the highlighted fields.",
      f
    );
  }

  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
    IllegalArgumentException.class,
  })
  ResponseEntity<?> malformed(Exception e) {
    return response(
      400,
      "INVALID_REQUEST",
      "Please provide valid field values.",
      Map.of()
    );
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  ResponseEntity<?> size(Exception e) {
    return response(
      413,
      "FILE_TOO_LARGE",
      "Choose a PDF no larger than 5 MiB.",
      Map.of()
    );
  }

  @ExceptionHandler({
    DataIntegrityViolationException.class,
    ObjectOptimisticLockingFailureException.class,
    PessimisticLockingFailureException.class,
  })
  ResponseEntity<?> conflict(Exception e) {
    return response(
      409,
      "CONFLICT",
      "The record already exists or was changed. Reload and try again.",
      Map.of()
    );
  }

  @ExceptionHandler(
    org.springframework.security.access.AccessDeniedException.class
  )
  ResponseEntity<?> denied(Exception e) {
    return response(
      403,
      "FORBIDDEN",
      "You do not have permission for this action.",
      Map.of()
    );
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<?> unexpected(Exception e) {
    org.slf4j.LoggerFactory.getLogger(Errors.class).error(
      "Request failed: {}",
      e.getClass().getSimpleName()
    );
    return response(
      500,
      "INTERNAL_ERROR",
      "We could not complete this action. Please try again.",
      Map.of()
    );
  }
}
