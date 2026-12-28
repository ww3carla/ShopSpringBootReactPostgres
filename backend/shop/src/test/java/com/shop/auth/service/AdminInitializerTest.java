package com.shop.auth.service;

import com.shop.auth.entity.Role;
import com.shop.auth.entity.User;
import com.shop.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    private static final String PASSWORD = "long-test-password";

    @Mock
    private UserRepository userRepository;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);

    private void run(String password) {
        new AdminInitializer(userRepository, encoder, " Admin ", password).run(null);
    }

    private User existing(String password, Role role) {
        User user = new User(1L, "admin", password, role);
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void createsAdminWithHashedPassword() {
        when(userRepository.findByUsername("admin")).thenReturn(Optional.empty());

        run(PASSWORD);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("admin");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(encoder.matches(PASSWORD, saved.getValue().getPassword())).isTrue();
    }

    @Test
    void activatesAdminLockedByMigration() {
        User user = existing(AdminInitializer.LOCKED_PASSWORD, Role.ADMIN);

        run(PASSWORD);

        verify(userRepository).save(user);
        assertThat(encoder.matches(PASSWORD, user.getPassword())).isTrue();
    }

    @Test
    void keepsPasswordOfWorkingAdmin() {
        String hash = encoder.encode("another-password");
        User user = existing(hash, Role.ADMIN);

        run(PASSWORD);

        verify(userRepository, never()).save(any());
        assertThat(user.getPassword()).isEqualTo(hash);
    }

    @Test
    void neverPromotesCustomer() {
        User user = existing(encoder.encode("customer-password"), Role.CUSTOMER);

        assertThatThrownBy(() -> run(PASSWORD)).isInstanceOf(IllegalStateException.class);

        verify(userRepository, never()).save(any());
        assertThat(user.getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void rejectsShortPasswordWithoutRevealingIt() {
        assertThatThrownBy(() -> run("short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageNotContaining("short");
        verifyNoInteractions(userRepository);
    }

    @Test
    void doesNothingWithoutPassword() {
        run("");
        verifyNoInteractions(userRepository);
    }
}
