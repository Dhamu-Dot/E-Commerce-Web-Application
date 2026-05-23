package com.example.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Separate config for PasswordEncoder.
 *
 * WHY THIS FILE EXISTS:
 * ------------------------------------------------------------------
 * SecurityConfig injects UserService (via @RequiredArgsConstructor).
 * UserService injects PasswordEncoder.
 * If PasswordEncoder were declared as a @Bean inside SecurityConfig,
 * Spring would hit a circular dependency at startup:
 *   SecurityConfig → UserService → PasswordEncoder → SecurityConfig
 *
 * Moving PasswordEncoder here breaks that cycle completely.
 * ------------------------------------------------------------------
 */
@Configuration
public class AppConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
