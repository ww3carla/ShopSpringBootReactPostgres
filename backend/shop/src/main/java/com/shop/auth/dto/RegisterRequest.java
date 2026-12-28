package com.shop.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotNull(message = "Numele de utilizator este obligatoriu.")
        @Pattern(regexp = "[A-Za-z0-9._@+-]{3,50}",
                message = "Numele de utilizator trebuie să aibă 3-50 de caractere: litere, cifre sau . _ @ + -")
        String username,

        // BCrypt only uses the first 72 bytes of a password.
        @NotBlank(message = "Parola este obligatorie.")
        @Size(min = 8, max = 72, message = "Parola trebuie să aibă între 8 și 72 de caractere.")
        String password
) {

    public RegisterRequest {
        username = username == null ? null : username.trim();
    }

    // The default record toString() would print the password if the object is ever logged.
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", password=***]";
    }
}
