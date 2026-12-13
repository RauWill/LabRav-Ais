package com.example.ordersystem.service;

import com.example.ordersystem.domain.UserEntity;
import com.example.ordersystem.dto.AuthDtos.*;
import com.example.ordersystem.exception.ApiException;
import com.example.ordersystem.repository.UserRepository;
import com.example.ordersystem.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public UserProfileResponse register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Пароли не совпадают");
        }
        String normalizedUsername = request.username().trim();
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с именем '" + normalizedUsername + "' уже существует");
        }

        UserEntity user = new UserEntity(
                normalizedUsername,
                passwordEncoder.encode(request.password()),
                "ROLE_USER"
        );
        UserEntity saved = userRepository.save(user);
        return new UserProfileResponse(saved.getId(), saved.getUsername(), saved.getRole());
    }

    public TokenResponse login(LoginRequest request) {
        String normalizedUsername = request.username().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedUsername, request.password())
        );

        UserEntity user = userRepository.findByUsername(normalizedUsername)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));

        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return new TokenResponse(token, "Bearer", jwtService.getExpirationSeconds(), user.getUsername());
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(String username) {
        UserEntity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        return new UserProfileResponse(user.getId(), user.getUsername(), user.getRole());
    }
}
