package com.example.order_service.application.common;

/**
 * Command handler — single-responsibility: 1 handler xử lý đúng 1 command.
 */
public interface CommandHandler<C extends Command<R>, R> {
    R handle(C command);
}
