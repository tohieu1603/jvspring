package com.example.auth_service.config;

import com.example.auth_service.domain.service.AuthenticationDomainService;
import com.example.auth_service.domain.service.TokenDomainService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for Domain Services
 * Domain services are stateless and can be shared beans
 */
@Configuration
public class DomainServiceConfig {

    @Bean
    public AuthenticationDomainService authenticationDomainService() {
        return new AuthenticationDomainService();
    }

    @Bean
    public TokenDomainService tokenDomainService() {
        return new TokenDomainService();
    }
}
