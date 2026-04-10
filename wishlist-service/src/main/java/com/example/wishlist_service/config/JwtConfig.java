package com.example.wishlist_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.microservices.common.security.JwtTokenValidator;

@Configuration
public class JwtConfig {

    @Bean
    public JwtTokenValidator jwtTokenValidator(@Value("${jwt.secret}") String jwtSecret) {
        return new JwtTokenValidator(jwtSecret);
    }
}
