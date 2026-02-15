package com.example.auth_service.infrastructure.persistence;

import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.Email;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.model.user.valueobject.Username;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.infrastructure.persistence.jpa.entity.RoleJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.entity.UserJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.RoleJpaRepository;
import com.example.auth_service.infrastructure.persistence.jpa.repository.UserJpaRepository;
import com.example.auth_service.infrastructure.persistence.mapper.UserMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of Domain UserRepository using JPA
 * Acts as an Adapter (Hexagonal Architecture / Ports & Adapters)
 */
@Repository
public class UserRepositoryImpl implements UserRepository {

    private final UserJpaRepository jpaRepository;
    private final RoleJpaRepository roleJpaRepository;
    private final UserMapper mapper;

    public UserRepositoryImpl(
        UserJpaRepository jpaRepository,
        RoleJpaRepository roleJpaRepository,
        UserMapper mapper
    ) {
        this.jpaRepository = jpaRepository;
        this.roleJpaRepository = roleJpaRepository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public User save(User user) {
        // Load role entities
        Set<Long> roleIds = user.getRoleIds().stream()
            .map(roleId -> roleId.getValue())
            .collect(Collectors.toSet());

        Set<RoleJpaEntity> roleEntities = roleJpaRepository.findByIdIn(roleIds)
            .stream()
            .collect(Collectors.toSet());

        UserJpaEntity entity;

        if (user.getId() == null) {
            // New user
            entity = mapper.toJpaEntity(user, roleEntities);
            entity = jpaRepository.save(entity);

            // Set ID back to domain model
            user.setId(UserId.of(entity.getId()));
        } else {
            // Existing user - update
            entity = jpaRepository.findById(user.getId().getValue())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

            mapper.updateJpaEntity(user, entity, roleEntities);
            entity = jpaRepository.save(entity);
        }

        return mapper.toDomain(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findById(UserId userId) {
        return jpaRepository.findById(userId.getValue())
            .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByUsername(Username username) {
        return jpaRepository.findByUsername(username.getValue())
            .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(Email email) {
        return jpaRepository.findByEmail(email.getValue())
            .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByUsername(Username username) {
        return jpaRepository.existsByUsername(username.getValue());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(Email email) {
        return jpaRepository.existsByEmail(email.getValue());
    }

    @Override
    @Transactional
    public void delete(User user) {
        if (user.getId() != null) {
            jpaRepository.deleteById(user.getId().getValue());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByIdWithRoles(UserId userId) {
        return jpaRepository.findByIdWithRoles(userId.getValue())
            .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByUsernameWithRoles(Username username) {
        return jpaRepository.findByUsernameWithRoles(username.getValue())
            .map(mapper::toDomain);
    }
}
