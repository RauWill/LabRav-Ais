package com.example.ordersystem.config;

import com.example.ordersystem.domain.UserEntity;
import com.example.ordersystem.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    @Bean
    public ApplicationRunner createAdmin(
            UserRepository users,
            PasswordEncoder encoder,
            @Value("${app.admin.username:admin}") String username,
            @Value("${app.admin.password:}") String password
    ) {
        return args -> {
            if (password.isBlank()) {
                return;
            }
            if (password.length() < 8) {
                throw new IllegalArgumentException("Admin password must contain at least 8 characters");
            }
            var existing = users.findByUsername(username);
            if (existing.isPresent()) {
                if (!"ROLE_ADMIN".equals(existing.get().getRole())) {
                    throw new IllegalStateException("Admin username is already used by a regular user");
                }
                return;
            }
            users.save(new UserEntity(username, encoder.encode(password), "ROLE_ADMIN"));
        };
    }
}
