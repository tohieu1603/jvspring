package com.example.user_profile_service.security;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserProfileJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtTokenValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtTokenValidator;
    }
}
