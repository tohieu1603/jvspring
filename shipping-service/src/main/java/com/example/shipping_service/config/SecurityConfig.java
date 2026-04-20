package com.example.shipping_service.config;

import com.example.shipping_service.config.ShippingJwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final ShippingJwtAuthenticationFilter jwtFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/**", "/h2-console/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/shipments/tracking/**").permitAll()
                // Internal service-to-service (payment → auto-create shipment)
                .requestMatchers(HttpMethod.POST, "/api/shipments/internal").permitAll()
                // Admin-only endpoints
                .requestMatchers(HttpMethod.POST, "/api/shipments").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/shipments/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/shipments/**/delivered").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/shipments/status/**").hasRole("ADMIN")
                // Authenticated endpoints
                .requestMatchers(HttpMethod.GET, "/api/shipments/order/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/shipments/my").authenticated()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .headers(h -> h.frameOptions(f -> f.disable()));

        return http.build();
    }
}
