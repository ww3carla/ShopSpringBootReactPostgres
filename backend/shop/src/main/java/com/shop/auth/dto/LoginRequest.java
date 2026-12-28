package com.shop.auth.dto;

public record LoginRequest(String username, String password) {

    // The default record toString() would print the password if the object is ever logged.
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=***]";
    }
}
