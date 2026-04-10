package com.example.auth_service.application.query;

import com.example.auth_service.application.common.QueryHandler;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.Permission;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.domain.repository.RoleRepository;
import com.example.auth_service.domain.repository.PermissionRepository;
import com.example.auth_service.domain.service.AuthenticationDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Query Handler for CheckPermissionQuery
 */
@Service
@Transactional(readOnly = true)
public class CheckPermissionQueryHandler implements QueryHandler<CheckPermissionQuery, Boolean> {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AuthenticationDomainService authenticationService;

    public CheckPermissionQueryHandler(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PermissionRepository permissionRepository,
        AuthenticationDomainService authenticationService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.authenticationService = authenticationService;
    }

    @Override
    public Boolean handle(CheckPermissionQuery query) {
        // Find user
        User user = userRepository.findByIdWithRoles(UserId.of(query.getUserId()))
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Load roles
        List<Role> roles = roleRepository.findByIdIn(user.getRoleIds());

        // Load all permissions
        Set<Long> permissionIds = roles.stream()
            .flatMap(role -> role.getPermissionIds().stream())
            .map(permId -> permId.getValue())
            .collect(Collectors.toSet());

        List<Permission> permissions = permissionRepository.findByIdIn(
            permissionIds.stream()
                .map(id -> com.example.auth_service.domain.model.role.valueobject.PermissionId.of(id))
                .collect(Collectors.toSet())
        );

        // Check if any permission matches
        return permissions.stream()
            .anyMatch(perm -> perm.getName().getValue().equals(query.getPermissionName()));
    }
}
