package com.example.cart_service.config;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import org.springframework.stereotype.Component;

@Component
public class CartJwtAuthenticationFilter extends JwtAuthenticationFilter {

    public CartJwtAuthenticationFilter(JwtTokenValidator jwtTokenValidator) {
        super(jwtTokenValidator);
    }
}
