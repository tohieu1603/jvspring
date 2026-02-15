package com.example.auth_service.application.common;

/**
 * Interface for Command Handlers
 * Implements single responsibility - one handler per command
 */
public interface CommandHandler<C extends Command<R>, R> {
    /**
     * Handle the command
     * @param command the command to handle
     * @return the result
     */
    R handle(C command);
}
