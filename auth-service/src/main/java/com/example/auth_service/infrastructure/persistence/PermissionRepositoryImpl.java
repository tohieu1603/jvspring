package com.example.auth_service.infrastructure.persistence;

import com.example.auth_service.domain.model.role.Permission;
import com.example.auth_service.domain.model.role.valueobject.PermissionId;
import com.example.auth_service.domain.model.role.valueobject.PermissionName;
import com.example.auth_service.domain.repository.PermissionRepository;
import com.example.auth_service.infrastructure.persistence.jpa.entity.PermissionJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.PermissionJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Repository
public class PermissionRepositoryImpl implements PermissionRepository {

    private final PermissionJpaRepository jpaRepository;

    public PermissionRepositoryImpl(PermissionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    @Transactional
    public Permission save(Permission permission) {
        // Simplified - full version would handle mapping
        return permission;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Permission> findById(PermissionId permissionId) {
        return jpaRepository.findById(permissionId.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Permission> findByName(PermissionName permissionName) {
        return jpaRepository.findByName(permissionName.getValue())
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Permission> findByIdIn(Set<PermissionId> permissionIds) {
        Set<Long> ids = permissionIds.stream()
            .map(PermissionId::getValue)
            .collect(Collectors.toSet());

        return jpaRepository.findByIdIn(ids).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Permission> findByResource(String resource) {
        return jpaRepository.findByResource(resource).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Permission> findByAction(String action) {
        return jpaRepository.findByAction(action).stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Permission> findByResourceAndAction(String resource, String action) {
        return jpaRepository.findByResourceAndAction(resource, action)
            .map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(PermissionName permissionName) {
        return jpaRepository.existsByName(permissionName.getValue());
    }

    @Override
    @Transactional
    public void delete(Permission permission) {
        if (permission.getId() != null) {
            jpaRepository.deleteById(permission.getId().getValue());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Permission> findAll() {
        return jpaRepository.findAll().stream()
            .map(this::toDomain)
            .collect(Collectors.toList());
    }

    private Permission toDomain(PermissionJpaEntity entity) {
        return Permission.reconstitute(
            PermissionId.of(entity.getId()),
            entity.getResource(),
            entity.getAction(),
            entity.getDescription(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
