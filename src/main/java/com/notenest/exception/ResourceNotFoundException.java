package com.notenest.exception;

/**
 * Thrown when a requested database record (note, user, subject, request) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
