package com.shop.auth.dto;

import jakarta.validation.constraints.NotBlank;

// No length rules here: accounts created before the rules existed must still be able to log in.
public record LoginRequest(
        @NotBlank(message = "Numele de utilizator este obligatoriu.")
        String username,

        @NotBlank(message = "Parola este obligatorie.")
        String password
) {

    // The default record toString() would print the password if the object is ever logged.
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=***]";
    }
}
