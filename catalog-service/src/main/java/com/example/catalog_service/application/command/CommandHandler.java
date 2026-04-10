package com.example.catalog_service.application.command;

/**
 * Command handler interface for CQRS pattern.
 */
public interface CommandHandler<C extends Command<R>, R> {
    R handle(C command);
}
