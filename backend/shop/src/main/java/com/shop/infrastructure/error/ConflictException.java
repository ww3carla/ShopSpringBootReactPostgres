package com.shop.infrastructure.error;

/** The request is valid but clashes with the current data. Returned as 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
