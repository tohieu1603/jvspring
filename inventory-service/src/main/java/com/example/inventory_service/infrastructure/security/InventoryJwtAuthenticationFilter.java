package com.example.inventory_service.infrastructure.security;

import org.springframework.stereotype.Component;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class InventoryJwtAuthenticationFilter extends JwtAuthenticationFilter {
    private final JwtTokenValidator jwtValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtValidator;
    }
}
