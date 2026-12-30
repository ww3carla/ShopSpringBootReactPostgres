package com.shop.auth.service;

import com.shop.auth.dto.JwtResponse;
import com.shop.auth.dto.LoginRequest;
import com.shop.auth.dto.RegisterRequest;
import com.shop.auth.entity.Role;
import com.shop.auth.entity.User;
import com.shop.auth.repository.UserRepository;
import com.shop.auth.security.JwtUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service // ← acesta lipsește sau este șters
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtils jwtUtils;
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    public JwtResponse login(LoginRequest dto) {
        // 1. autentificare (register salvează username-ul cu litere mici, deci căutăm la fel)
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.username().trim().toLowerCase(), dto.password())
        );

        // 2. extragem UserDetails (conține și autoritățile)
        UserDetails user = (UserDetails) auth.getPrincipal();
        String role = user.getAuthorities().iterator().next().getAuthority(); // "ADMIN" sau "CUSTOMER"

        // 3. generăm token cu rolul real
        String token = jwtUtils.generateToken(user.getUsername(), role);

        return new JwtResponse(token, role);
    }

    public JwtResponse register(RegisterRequest dto) {
        String username = dto.username().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new EmailAlreadyExistsException();
        }

        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(dto.password()))
                .role(Role.CUSTOMER)
                .build();

        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException();
        }

        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, dto.password())
        );

        UserDetails user1 = (UserDetails) auth.getPrincipal();
        String role = user1.getAuthorities().iterator().next().getAuthority();

        String token = jwtUtils.generateToken(user1.getUsername(), role);
        return new JwtResponse(token, role);
    }
}