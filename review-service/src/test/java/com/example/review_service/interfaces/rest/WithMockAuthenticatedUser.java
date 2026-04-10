package com.example.review_service.interfaces.rest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.test.context.support.WithSecurityContext;

/**
 * Custom security annotation that places an {@link com.microservices.common.security.AuthenticatedUser}
 * as the principal in the Spring Security context.
 *
 * <p>Usage:
 * <pre>{@code
 *   @WithMockAuthenticatedUser(userId = 42, username = "alice", roles = {"USER"})
 * }</pre>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Inherited
@WithSecurityContext(factory = WithMockAuthenticatedUserSecurityContextFactory.class)
public @interface WithMockAuthenticatedUser {

    long userId() default 1L;

    String username() default "testuser";

    String[] roles() default {"USER"};
}
