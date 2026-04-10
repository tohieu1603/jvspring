package com.example.auth_service.application.query;

import com.example.auth_service.application.common.QueryHandler;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.domain.repository.RoleRepository;
import com.example.auth_service.domain.service.AuthenticationDomainService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Query Handler for CheckRoleQuery
 */
@Service
@Transactional(readOnly = true)
public class CheckRoleQueryHandler implements QueryHandler<CheckRoleQuery, Boolean> {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuthenticationDomainService authenticationService;

    public CheckRoleQueryHandler(
        UserRepository userRepository,
        RoleRepository roleRepository,
        AuthenticationDomainService authenticationService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.authenticationService = authenticationService;
    }

    @Override
    public Boolean handle(CheckRoleQuery query) {
        // Find user
        User user = userRepository.findByIdWithRoles(UserId.of(query.getUserId()))
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Load roles
        List<Role> roles = roleRepository.findByIdIn(user.getRoleIds());

        // Use domain service to check role
        return authenticationService.hasRole(user, roles, query.getRoleName());
    }
}
