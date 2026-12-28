package com.shop.auth.dto;

public record JwtResponse(String token, String role) {

    // A logged token can be reused until it expires, so it must not be printed.
    @Override
    public String toString() {
        return "JwtResponse[token=***, role=" + role + "]";
    }
}
