package com.example.auth_service.infrastructure.security;

import com.example.auth_service.domain.model.user.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Adapter implementing domain PasswordEncoder interface using Spring Security BCryptPasswordEncoder
 */
@Component
public class BCryptPasswordEncoderAdapter implements User.PasswordEncoder {

    private final PasswordEncoder delegate;

    public BCryptPasswordEncoderAdapter(PasswordEncoder delegate) {
        this.delegate = delegate;
    }

    @Override
    public String encode(String rawPassword) {
        return delegate.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String encodedPassword) {
        return delegate.matches(rawPassword, encodedPassword);
    }
}
