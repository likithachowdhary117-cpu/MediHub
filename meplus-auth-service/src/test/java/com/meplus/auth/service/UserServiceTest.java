package com.meplus.auth.service;

import com.meplus.auth.dto.AuthResponse;
import com.meplus.auth.dto.RegisterRequest;
import com.meplus.auth.model.Role;
import com.meplus.auth.model.User;
import com.meplus.auth.repository.UserRepository;
import com.meplus.auth.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserServiceTest {

    @Test
    void registerCreatesUserAndReturnsBearerToken() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        JwtTokenProvider tokenProvider = new JwtTokenProvider(
                "defaultSecretKeyForMePlusBackendSystemDevelopment123456789012345678901234567890",
                86400000);
        UserService userService = new UserService(userRepository, passwordEncoder, tokenProvider);

        RegisterRequest request = new RegisterRequest("alice", "secret", "alice@example.com", Role.ADMIN, 1L);

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(42L);
            return user;
        });
        when(userRepository.findByUsername("alice")).thenReturn(Optional.empty());

        AuthResponse response = userService.register(request);

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getUser().getUsername()).isEqualTo("alice");
        assertThat(response.getUser().getId()).isEqualTo(42L);
    }
}
