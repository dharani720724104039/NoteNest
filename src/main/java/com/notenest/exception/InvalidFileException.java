package com.notenest.exception;

/**
 * Thrown in Phase 4 when an uploaded file fails type or size checks.
 */
public class InvalidFileException extends RuntimeException {
    public InvalidFileException(String message) {
        super(message);
    }
}
