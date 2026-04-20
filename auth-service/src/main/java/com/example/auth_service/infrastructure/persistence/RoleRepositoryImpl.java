package com.example.auth_service.infrastructure.persistence;

import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.valueobject.RoleId;
import com.example.auth_service.domain.model.role.valueobject.RoleName;
import com.example.auth_service.domain.model.role.valueobject.PermissionId;
import com.example.auth_service.domain.repository.RoleRepository;
import com.example.auth_service.infrastructure.persistence.jpa.entity.RoleJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.RoleJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class RoleRepositoryImpl implements RoleRepository {

    private final RoleJpaRepository jpaRepository;

    public RoleRepositoryImpl(RoleJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    public Role save(Role role) {
        // Simplified implementation - full version would handle permissions
        return role; // TODO: Implement full mapping
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Role> findById(RoleId roleId) {
        return jpaRepository.findByIdWithPermissions(roleId.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Role> findByName(RoleName roleName) {
        return jpaRepository.findByNameWithPermissions(roleName.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Role> findByIdIn(Set<RoleId> roleIds) {
        Set<Long> ids = roleIds.stream()
            .map(RoleId::getValue)
            .collect(Collectors.toSet());

        return jpaRepository.findByIdInWithPermissions(ids).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Role> findByIdWithPermissions(RoleId roleId) {
        return jpaRepository.findByIdWithPermissions(roleId.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Role> findByNameWithPermissions(RoleName roleName) {
        return jpaRepository.findByNameWithPermissions(roleName.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(RoleName roleName) {
        return jpaRepository.existsByName(roleName.getValue());
    }

    @Override
    @Transactional
    public void delete(Role role) {
        if (role.getId() != null) {
            jpaRepository.deleteById(role.getId().getValue());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Role> findAll() {
        return jpaRepository.findAllWithPermissions().stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    private Role toDomain(RoleJpaEntity entity) {
        Set<PermissionId> permissionIds = entity.getPermissions().stream()
            .map(p -> PermissionId.of(p.getId()))
            .collect(Collectors.toSet());

        return Role.reconstitute(
            RoleId.of(entity.getId()),
            RoleName.of(entity.getName()),
            entity.getDescription(),
            permissionIds,
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
