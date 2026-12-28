package com.shop.auth.service;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException() {
        super("Numele de utilizator este deja folosit.");
    }
}
