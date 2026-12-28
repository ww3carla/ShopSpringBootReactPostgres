package com.shop.auth.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveDtoToStringTest {

    @Test
    void passwordsAndTokensAreNotPrinted() {
        assertThat(new LoginRequest("ana", "s3cret-value").toString())
                .contains("ana").doesNotContain("s3cret-value");
        assertThat(new RegisterRequest("ana", "s3cret-value").toString())
                .contains("ana").doesNotContain("s3cret-value");
        assertThat(new JwtResponse("header.payload.signature", "ADMIN").toString())
                .contains("ADMIN").doesNotContain("header.payload.signature");
    }
}
