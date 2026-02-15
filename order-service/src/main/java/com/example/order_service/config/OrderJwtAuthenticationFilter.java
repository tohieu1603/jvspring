package com.example.order_service.config;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import org.springframework.stereotype.Component;

@Component
public class OrderJwtAuthenticationFilter extends JwtAuthenticationFilter {

    public OrderJwtAuthenticationFilter(JwtTokenValidator jwtTokenValidator) {
        super(jwtTokenValidator);
    }
}
