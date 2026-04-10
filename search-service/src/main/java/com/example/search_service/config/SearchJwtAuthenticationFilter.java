package com.example.search_service.config;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SearchJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtTokenValidator;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtTokenValidator;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        // Public read endpoints
        return (method.equals("GET") && path.startsWith("/api/search"))
                || (method.equals("POST") && path.equals("/api/search"))
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/swagger-ui");
    }
}
