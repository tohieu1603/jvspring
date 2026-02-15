package com.example.auth_service.application.event;

import com.example.auth_service.domain.model.user.User.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Event Handler for User domain events
 * Handles side effects asynchronously
 */
@Component
public class UserEventHandler {

    private static final Logger log = LoggerFactory.getLogger(UserEventHandler.class);

    @Async
    @EventListener
    public void handleUserCreated(UserCreatedEvent event) {
        log.info("User created event: username={}, email={}, at={}",
            event.getUsername(), event.getEmail(), event.getOccurredOn());
        // TODO: Send welcome email, analytics, etc.
    }

    @Async
    @EventListener
    public void handleUserLoggedIn(UserLoggedInEvent event) {
        log.info("User logged in event: userId={}, username={}, at={}",
            event.getUserId(), event.getUsername(), event.getOccurredOn());
        // TODO: Update last login, analytics, fraud detection, etc.
    }

    @Async
    @EventListener
    public void handlePasswordChanged(PasswordChangedEvent event) {
        log.info("Password changed event: userId={}, at={}",
            event.getUserId(), event.getOccurredOn());
        // TODO: Send notification email, security alert, etc.
    }

    @Async
    @EventListener
    public void handleEmailChanged(EmailChangedEvent event) {
        log.info("Email changed event: userId={}, oldEmail={}, newEmail={}, at={}",
            event.getUserId(), event.getOldEmail(), event.getNewEmail(), event.getOccurredOn());
        // TODO: Send verification email to new address
    }

    @Async
    @EventListener
    public void handleAccountLocked(AccountLockedEvent event) {
        log.warn("Account locked event: userId={}, username={}, at={}",
            event.getUserId(), event.getUsername(), event.getOccurredOn());
        // TODO: Send notification, security alert
    }
}
