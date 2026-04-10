package com.example.review_service.config;

import org.springframework.stereotype.Component;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ReviewJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtTokenValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtTokenValidator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        return (method.equals("GET") && path.startsWith("/api/reviews"))
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/h2-console");
    }
}
