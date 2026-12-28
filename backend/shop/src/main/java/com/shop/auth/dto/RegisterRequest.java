package com.shop.auth.dto;

public record RegisterRequest(String username, String password) {

    // The default record toString() would print the password if the object is ever logged.
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + ", password=***]";
    }
}
