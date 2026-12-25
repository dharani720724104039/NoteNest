package com.notenest.exception;

/**
 * Thrown in Phase 4 when an uploaded file matches an existing SHA-256 hash.
 */
public class DuplicateFileException extends RuntimeException {

    private final Object existingNote;

    public DuplicateFileException(String message, Object existingNote) {
        super(message);
        this.existingNote = existingNote;
    }

    public Object getExistingNote() {
        return existingNote;
    }
}
