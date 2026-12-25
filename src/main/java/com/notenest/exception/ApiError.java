package com.notenest.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Clean, consistent JSON error shape returned to the frontend.
 * Never includes Java stack traces, SQL details, or passwords.
 */
public class ApiError {

    private final Instant timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final Map<String, String> fieldErrors;
    private final Object details;

    public ApiError(int status, String error, String message, String path) {
        this(status, error, message, path, null, null);
    }

    public ApiError(int status, String error, String message, String path,
                    Map<String, String> fieldErrors, Object details) {
        this.timestamp = Instant.now();
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.fieldErrors = fieldErrors;
        this.details = details;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    public Object getDetails() {
        return details;
    }
}
