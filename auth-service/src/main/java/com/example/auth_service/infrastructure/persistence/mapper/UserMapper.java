package com.example.auth_service.infrastructure.persistence.mapper;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.example.auth_service.domain.model.role.valueobject.RoleId;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.AccountStatus;
import com.example.auth_service.domain.model.user.valueobject.Email;
import com.example.auth_service.domain.model.user.valueobject.Password;
import com.example.auth_service.domain.model.user.valueobject.PersonName;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.model.user.valueobject.Username;
import com.example.auth_service.infrastructure.persistence.jpa.entity.RoleJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.entity.UserJpaEntity;

/**
 * Mapper between Domain User and JPA UserEntity
 * Implements Anti-Corruption Layer pattern
 */
@Component
public class UserMapper {

    /**
     * Convert Domain User to JPA Entity
     */
    public UserJpaEntity toJpaEntity(User user, Set<RoleJpaEntity> roleEntities) {
        if (user == null) {
            return null;
        }

        return UserJpaEntity.builder()
            .id(user.getId() != null ? user.getId().getValue() : null)
            .username(user.getUsername().getValue())
            .email(user.getEmail().getValue())
            .password(user.getPassword().getValue())
            .firstName(user.getPersonName().getFirstName())
            .lastName(user.getPersonName().getLastName())
            .enabled(user.getAccountStatus().isEnabled())
            .accountNonExpired(user.getAccountStatus().isAccountNonExpired())
            .accountNonLocked(user.getAccountStatus().isAccountNonLocked())
            .credentialsNonExpired(user.getAccountStatus().isCredentialsNonExpired())
            .lastLogin(user.getAccountStatus().getLastLogin())
            .tokenVersion(user.getTokenVersion())
            .roles(roleEntities)
            .createdAt(user.getCreatedAt())
            .updatedAt(user.getUpdatedAt())
            .build();
    }

    /**
     * Convert JPA Entity to Domain User
     */
    public User toDomain(UserJpaEntity entity) {
        if (entity == null) {
            return null;
        }

        Set<RoleId> roleIds = entity.getRoles().stream()
            .map(role -> RoleId.of(role.getId()))
            .collect(Collectors.toSet());

        return User.reconstitute(
            UserId.of(entity.getId()),
            Username.of(entity.getUsername()),
            Email.of(entity.getEmail()),
            Password.createEncoded(entity.getPassword()),
            PersonName.of(entity.getFirstName(), entity.getLastName()),
            AccountStatus.of(
                entity.getEnabled(),
                entity.getAccountNonExpired(),
                entity.getAccountNonLocked(),
                entity.getCredentialsNonExpired(),
                entity.getLastLogin()
            ),
            roleIds,
            entity.getTokenVersion() != null ? entity.getTokenVersion() : 1,
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }

    /**
     * Update JPA entity from Domain User (for update operations)
     */
    public void updateJpaEntity(User user, UserJpaEntity entity, Set<RoleJpaEntity> roleEntities) {
        entity.setUsername(user.getUsername().getValue());
        entity.setEmail(user.getEmail().getValue());
        entity.setPassword(user.getPassword().getValue());
        entity.setFirstName(user.getPersonName().getFirstName());
        entity.setLastName(user.getPersonName().getLastName());
        entity.setEnabled(user.getAccountStatus().isEnabled());
        entity.setAccountNonExpired(user.getAccountStatus().isAccountNonExpired());
        entity.setAccountNonLocked(user.getAccountStatus().isAccountNonLocked());
        entity.setCredentialsNonExpired(user.getAccountStatus().isCredentialsNonExpired());
        entity.setLastLogin(user.getAccountStatus().getLastLogin());
        entity.setTokenVersion(user.getTokenVersion());
        entity.setRoles(roleEntities);
        entity.setUpdatedAt(user.getUpdatedAt());
    }
}
