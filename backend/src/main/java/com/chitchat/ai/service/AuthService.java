package com.chitchat.ai.service;

import com.chitchat.ai.dto.AuthDtos;
import com.chitchat.ai.entity.Role;
import com.chitchat.ai.entity.User;
import com.chitchat.ai.exception.ApiException;
import com.chitchat.ai.repository.UserRepository;
import com.chitchat.ai.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        User user = User.builder()
                .name(request.name().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .createdAt(Instant.now())
                .build();
        try {
            user = userRepository.save(user);
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        return new AuthDtos.AuthResponse(jwtService.generateToken(user), toUserResponse(user));
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        User user = userRepository.findByEmail(request.email().trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password."));
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        return new AuthDtos.AuthResponse(jwtService.generateToken(user), toUserResponse(user));
    }

    public AuthDtos.UserResponse getUser(String userId) {
        return userRepository.findById(userId)
                .map(AuthService::toUserResponse)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));
    }

    public static AuthDtos.UserResponse toUserResponse(User user) {
        return new AuthDtos.UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
