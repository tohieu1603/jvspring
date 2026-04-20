package com.example.auth_service.application.service;

import com.example.auth_service.application.dto.UserDTO;
import com.example.auth_service.application.query.*;
import com.example.auth_service.interfaces.rest.dto.TokenValidationResponse;
import com.microservices.common.dto.CursorPage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application Service for Query (read-only) operations.
 * Facade that controllers should use for all read operations.
 */
@Service
@Transactional(readOnly = true)
public class UserQueryApplicationService {

    private final GetUserByIdQueryHandler getUserByIdHandler;
    private final GetUserByUsernameQueryHandler getUserByUsernameHandler;
    private final CheckPermissionQueryHandler checkPermissionHandler;
    private final CheckRoleQueryHandler checkRoleHandler;
    private final ValidateTokenQueryHandler validateTokenHandler;
    private final ValidateTokenFullQueryHandler validateTokenFullHandler;
    private final ListUsersCursorQueryHandler listUsersCursorHandler;

    public UserQueryApplicationService(
        GetUserByIdQueryHandler getUserByIdHandler,
        GetUserByUsernameQueryHandler getUserByUsernameHandler,
        CheckPermissionQueryHandler checkPermissionHandler,
        CheckRoleQueryHandler checkRoleHandler,
        ValidateTokenQueryHandler validateTokenHandler,
        ValidateTokenFullQueryHandler validateTokenFullHandler,
        ListUsersCursorQueryHandler listUsersCursorHandler
    ) {
        this.getUserByIdHandler = getUserByIdHandler;
        this.getUserByUsernameHandler = getUserByUsernameHandler;
        this.checkPermissionHandler = checkPermissionHandler;
        this.checkRoleHandler = checkRoleHandler;
        this.validateTokenHandler = validateTokenHandler;
        this.validateTokenFullHandler = validateTokenFullHandler;
        this.listUsersCursorHandler = listUsersCursorHandler;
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

    /** Full 4-layer token validation for inter-service calls. */
    public TokenValidationResponse validateTokenFull(String token) {
        return validateTokenFullHandler.handle(new ValidateTokenFullQuery(token));
    }

    /** Cursor-based pagination of users. */
    public CursorPage<UserDTO> listUsersByCursor(Long cursor, int size) {
        return listUsersCursorHandler.handle(new ListUsersCursorQuery(cursor, size));
    }
}
