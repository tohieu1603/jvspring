package com.example.auth_service.application.service;

import com.example.auth_service.application.dto.UserDTO;
import com.example.auth_service.application.query.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application Service for User Query operations
 * Facade for read-only operations
 */
@Service
@Transactional(readOnly = true)
public class UserQueryApplicationService {

    private final GetUserByIdQueryHandler getUserByIdHandler;
    private final GetUserByUsernameQueryHandler getUserByUsernameHandler;
    private final CheckPermissionQueryHandler checkPermissionHandler;
    private final CheckRoleQueryHandler checkRoleHandler;
    private final ValidateTokenQueryHandler validateTokenHandler;

    public UserQueryApplicationService(
        GetUserByIdQueryHandler getUserByIdHandler,
        GetUserByUsernameQueryHandler getUserByUsernameHandler,
        CheckPermissionQueryHandler checkPermissionHandler,
        CheckRoleQueryHandler checkRoleHandler,
        ValidateTokenQueryHandler validateTokenHandler
    ) {
        this.getUserByIdHandler = getUserByIdHandler;
        this.getUserByUsernameHandler = getUserByUsernameHandler;
        this.checkPermissionHandler = checkPermissionHandler;
        this.checkRoleHandler = checkRoleHandler;
        this.validateTokenHandler = validateTokenHandler;
    }

    public UserDTO getUserById(Long userId) {
        return getUserByIdHandler.handle(new GetUserByIdQuery(userId));
    }

    public UserDTO getUserByUsername(String username) {
        return getUserByUsernameHandler.handle(new GetUserByUsernameQuery(username));
    }

    public boolean checkPermission(Long userId, String permission) {
        return checkPermissionHandler.handle(new CheckPermissionQuery(userId, permission));
    }

    public boolean checkRole(Long userId, String role) {
        return checkRoleHandler.handle(new CheckRoleQuery(userId, role));
    }

    public boolean validateToken(String token) {
        return validateTokenHandler.handle(new ValidateTokenQuery(token));
    }
}
