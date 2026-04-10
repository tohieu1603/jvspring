package com.example.flash_sale_service.config;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import org.springframework.stereotype.Component;

@Component
public class FlashSaleJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtTokenValidator;

    public FlashSaleJwtAuthenticationFilter(JwtTokenValidator jwtTokenValidator) {
        this.jwtTokenValidator = jwtTokenValidator;
    }

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtTokenValidator;
    }
}
