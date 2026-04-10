package com.example.auth_service.application.query;

import com.example.auth_service.application.common.QueryHandler;
import com.example.auth_service.application.dto.UserDTO;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.Username;
import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.Permission;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.domain.repository.RoleRepository;
import com.example.auth_service.domain.repository.PermissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Query Handler for GetUserByUsernameQuery
 */
@Service
@Transactional(readOnly = true)
public class GetUserByUsernameQueryHandler implements QueryHandler<GetUserByUsernameQuery, UserDTO> {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public GetUserByUsernameQueryHandler(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PermissionRepository permissionRepository
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    @Override
    public UserDTO handle(GetUserByUsernameQuery query) {
        // Find user with roles
        User user = userRepository.findByUsernameWithRoles(Username.of(query.getUsername()))
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Load roles
        List<Role> roles = roleRepository.findByIdIn(user.getRoleIds());

        // Load permissions from roles
        Set<Long> permissionIds = roles.stream()
            .flatMap(role -> role.getPermissionIds().stream())
            .map(permId -> permId.getValue())
            .collect(Collectors.toSet());

        List<Permission> permissions = permissionRepository.findByIdIn(
            permissionIds.stream()
                .map(id -> com.example.auth_service.domain.model.role.valueobject.PermissionId.of(id))
                .collect(Collectors.toSet())
        );

        // Build DTO
        return mapToDTO(user, roles, permissions);
    }

    private UserDTO mapToDTO(User user, List<Role> roles, List<Permission> permissions) {
        return UserDTO.builder()
            .id(user.getId().getValue())
            .username(user.getUsername().getValue())
            .email(user.getEmail().getValue())
            .firstName(user.getPersonName().getFirstName())
            .lastName(user.getPersonName().getLastName())
            .enabled(user.getAccountStatus().isEnabled())
            .accountNonExpired(user.getAccountStatus().isAccountNonExpired())
            .accountNonLocked(user.getAccountStatus().isAccountNonLocked())
            .credentialsNonExpired(user.getAccountStatus().isCredentialsNonExpired())
            .roles(roles.stream()
                .map(role -> role.getName().getValue())
                .collect(Collectors.toSet()))
            .permissions(permissions.stream()
                .map(perm -> perm.getName().getValue())
                .collect(Collectors.toSet()))
            .createdAt(user.getCreatedAt())
            .updatedAt(user.getUpdatedAt())
            .lastLogin(user.getAccountStatus().getLastLogin())
            .build();
    }
}
