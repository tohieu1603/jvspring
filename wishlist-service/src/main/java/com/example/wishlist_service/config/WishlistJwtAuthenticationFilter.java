package com.example.wishlist_service.config;

import org.springframework.stereotype.Component;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class WishlistJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtTokenValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtTokenValidator;
    }
}
