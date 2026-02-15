package com.example.category_service.infrastructure.security;

import org.springframework.stereotype.Component;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;

/**
 * Category service JWT authentication filter.
 * Extends base filter from common-lib.
 */
@Component
public class CategoryJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtValidator;

    public CategoryJwtAuthenticationFilter(JwtTokenValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtValidator;
    }
}
