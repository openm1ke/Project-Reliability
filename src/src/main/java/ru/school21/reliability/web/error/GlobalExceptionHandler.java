package ru.school21.reliability.web.error;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import java.time.Instant;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Maps server exceptions to predictable API responses without internals leakage. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final String INTERNAL_ERROR_MESSAGE =
      "Unexpected server error. Please try again later.";
  private static final String UPSTREAM_TIMEOUT_MESSAGE =
      "Upstream service timeout. Please try again later.";
  private static final String RATE_LIMIT_MESSAGE =
      "Too many requests. Please retry later.";
  private static final String CIRCUIT_BREAKER_OPEN_MESSAGE =
      "Upstream service is temporarily unavailable. Please try again later.";
  private static final Set<String> TIMEOUT_EXCEPTION_NAMES =
      Set.of("SocketTimeoutException", "HttpTimeoutException", "ConnectTimeoutException");

  /** Handles blocked calls when circuit breaker is open. */
  @ExceptionHandler(CallNotPermittedException.class)
  public ResponseEntity<ApiErrorResponse> handleCircuitBreakerOpen() {
    return buildResponse(HttpStatus.SERVICE_UNAVAILABLE, CIRCUIT_BREAKER_OPEN_MESSAGE);
  }

  /** Handles rejected requests due to rate limiting. */
  @ExceptionHandler(RequestNotPermitted.class)
  public ResponseEntity<ApiErrorResponse> handleRateLimitExceeded() {
    return buildResponse(HttpStatus.TOO_MANY_REQUESTS, RATE_LIMIT_MESSAGE);
  }

  /** Handles external HTTP access errors and maps timeout to 504. */
  @ExceptionHandler(ResourceAccessException.class)
  public ResponseEntity<ApiErrorResponse> handleResourceAccessException(
      ResourceAccessException exception) {
    if (isTimeout(exception)) {
      return buildResponse(HttpStatus.GATEWAY_TIMEOUT, UPSTREAM_TIMEOUT_MESSAGE);
    }
    return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE);
  }

  /** Handles unhandled exceptions in a unified and safe format. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiErrorResponse> handleUnhandledException() {
    return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR_MESSAGE);
  }

  private ResponseEntity<ApiErrorResponse> buildResponse(HttpStatus status, String message) {
    ApiErrorResponse response =
        new ApiErrorResponse(
            Instant.now(), status.value(), status.getReasonPhrase(), message);
    return ResponseEntity.status(status).body(response);
  }

  private boolean isTimeout(Throwable exception) {
    Throwable current = exception;
    while (current != null) {
      if (TIMEOUT_EXCEPTION_NAMES.contains(current.getClass().getSimpleName())) {
        return true;
      }
      current = current.getCause();
    }
    return false;
  }
}
