package com.chitchat.ai.service;

import com.chitchat.ai.dto.AuthDtos;
import com.chitchat.ai.entity.User;
import com.chitchat.ai.exception.ApiException;
import com.chitchat.ai.repository.UserRepository;
import com.chitchat.ai.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registrationHashesPasswordAndReturnsOnlyPublicUserFields() {
        when(userRepository.existsByEmail("person@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId("user-1");
            return user;
        });
        when(jwtService.generateToken(any(User.class))).thenReturn("test-token");

        AuthDtos.AuthResponse response = authService.register(
                new AuthDtos.RegisterRequest("Person", "Person@Example.com", "secure-password"));

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals("person@example.com", savedUser.getValue().getEmail());
        assertTrue(passwordEncoder.matches("secure-password", savedUser.getValue().getPassword()));
        assertFalse(savedUser.getValue().getPassword().equals("secure-password"));
        assertEquals("user-1", response.user().id());
        assertEquals("test-token", response.token());
        assertEquals("person@example.com", response.user().email());
    }

    @Test
    void concurrentDuplicateRegistrationReturnsConflict() {
        when(userRepository.existsByEmail("person@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenThrow(new DuplicateKeyException("duplicate"));

        ApiException exception = assertThrows(ApiException.class, () -> authService.register(
                new AuthDtos.RegisterRequest("Person", "person@example.com", "secure-password")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    void loginRejectsAnIncorrectPassword() {
        User user = User.builder().id("user-1").email("person@example.com")
                .password(passwordEncoder.encode("correct-password")).build();
        when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.of(user));

        ApiException exception = assertThrows(ApiException.class, () -> authService.login(
                new AuthDtos.LoginRequest("Person@Example.com", "wrong-password")));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
    }
}
