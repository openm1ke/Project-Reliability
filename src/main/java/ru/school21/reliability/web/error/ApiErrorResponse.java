package ru.school21.reliability.web.error;

import java.time.Instant;

/** Standard error response body for API failures. */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message) {}
