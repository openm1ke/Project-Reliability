package ru.school21.reliability.web.error;

import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps server exceptions to predictable API responses without internals leakage. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final String INTERNAL_ERROR_MESSAGE =
      "Unexpected server error. Please try again later.";

  /** Handles unhandled exceptions in a unified and safe format. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiErrorResponse> handleUnhandledException() {
    ApiErrorResponse response =
        new ApiErrorResponse(
            Instant.now(),
            HttpStatus.INTERNAL_SERVER_ERROR.value(),
            HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
            INTERNAL_ERROR_MESSAGE);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
  }
}
