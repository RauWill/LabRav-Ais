package com.example.ordersystem.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Имя пользователя обязательно")
            @Size(min = 3, max = 50, message = "Длина имени от 3 до 50 символов")
            String username,

            @NotBlank(message = "Пароль обязателен")
            @Size(min = 6, max = 100, message = "Пароль должен быть не короче 6 символов")
            String password,

            @NotBlank(message = "Подтверждение пароля обязательно")
            String confirmPassword
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Имя пользователя обязательно")
            String username,

            @NotBlank(message = "Пароль обязателен")
            String password
    ) {}

    public record TokenResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            String username
    ) {}

    public record UserProfileResponse(
            Long id,
            String username,
            String role
    ) {}
}
