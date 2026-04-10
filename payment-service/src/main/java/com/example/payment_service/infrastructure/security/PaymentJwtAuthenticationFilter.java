package com.example.payment_service.infrastructure.security;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtValidator;
    }
}
