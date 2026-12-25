package com.notenest.exception;

/**
 * Thrown when registering with an email that is already taken.
 */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
