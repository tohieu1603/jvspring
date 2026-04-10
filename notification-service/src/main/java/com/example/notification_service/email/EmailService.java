package com.example.notification_service.email;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class EmailService {
    public void send(String to, String subject, String body) {
        log.info("Sending email to={}, subject={}", to, subject);
        // TODO: integrate with SMTP
    }
}
