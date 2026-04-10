package com.example.notification_service.config;

import org.springframework.stereotype.Component;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class NotificationJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtValidator;
    }
}
