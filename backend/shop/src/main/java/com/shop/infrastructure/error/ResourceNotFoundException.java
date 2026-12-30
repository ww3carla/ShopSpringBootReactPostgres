package com.shop.infrastructure.error;

/** Returned to the client as 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
