package com.shop.auth.controller;

import com.shop.auth.dto.LoginRequest;
import com.shop.auth.dto.JwtResponse;
import com.shop.auth.dto.RegisterRequest;
import com.shop.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public JwtResponse login(@Valid @RequestBody LoginRequest dto) {
        return authService.login(dto);
    }

    @PostMapping("/register")
    public JwtResponse register(@Valid @RequestBody RegisterRequest dto) { return authService.register(dto); }
}