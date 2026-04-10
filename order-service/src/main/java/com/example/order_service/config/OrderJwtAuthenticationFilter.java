package com.example.order_service.config;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtTokenValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtTokenValidator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/h2-console")
                || path.startsWith("/actuator");
    }
}
