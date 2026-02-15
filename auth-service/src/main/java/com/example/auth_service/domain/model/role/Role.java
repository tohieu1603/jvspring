package com.example.auth_service.domain.model.role;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.auth_service.domain.event.DomainEvent;
import com.example.auth_service.domain.model.role.valueobject.PermissionId;
import com.example.auth_service.domain.model.role.valueobject.RoleId;
import com.example.auth_service.domain.model.role.valueobject.RoleName;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * Role Aggregate Root
 * Manages role and its associated permissions
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "name", "description"})
public class Role {

    @EqualsAndHashCode.Include
    private RoleId id;
    private RoleName name;
    private String description;
    private Set<PermissionId> permissionIds;
    private Instant createdAt;
    private Instant updatedAt;

    // Domain events
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    // Private constructor
    private Role() {
        this.permissionIds = new HashSet<>();
    }

    /**
     * Factory method: Create new role
     */
    public static Role create(
        RoleName name,
        String description
    ) {
        Role role = new Role();
        role.name = name;
        role.description = description;
        role.createdAt = Instant.now();
        role.updatedAt = Instant.now();
        role.permissionIds = new HashSet<>();

        // Raise domain event
        role.addDomainEvent(new RoleCreatedEvent(
            role.name.getValue(),
            role.createdAt
        ));

        return role;
    }

    /**
     * Factory method: Reconstitute from persistence
     */
    public static Role reconstitute(
        RoleId id,
        RoleName name,
        String description,
        Set<PermissionId> permissionIds,
        Instant createdAt,
        Instant updatedAt
    ) {
        Role role = new Role();
        role.id = id;
        role.name = name;
        role.description = description;
        role.permissionIds = new HashSet<>(permissionIds);
        role.createdAt = createdAt;
        role.updatedAt = updatedAt;
        return role;
    }

    /**
     * Business Logic: Update description
     */
    public void updateDescription(String newDescription) {
        this.description = newDescription;
        this.updatedAt = Instant.now();
    }

    /**
     * Business Logic: Grant permission to role
     */
    public void grantPermission(PermissionId permissionId) {
        if (this.permissionIds.contains(permissionId)) {
            return; // Already has this permission
        }

        this.permissionIds.add(permissionId);
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new PermissionGrantedEvent(
            this.id.getValue(),
            permissionId.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Revoke permission from role
     */
    public void revokePermission(PermissionId permissionId) {
        if (!this.permissionIds.contains(permissionId)) {
            return; // Doesn't have this permission
        }

        this.permissionIds.remove(permissionId);
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new PermissionRevokedEvent(
            this.id.getValue(),
            permissionId.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Check if role has specific permission
     */
    public boolean hasPermission(PermissionId permissionId) {
        return this.permissionIds.contains(permissionId);
    }

    // Custom getter for permissionIds to return unmodifiable set
    public Set<PermissionId> getPermissionIds() {
        return Collections.unmodifiableSet(permissionIds);
    }

    // Package-private setter for ID
    void setId(RoleId id) {
        if (this.id != null) {
            throw new IllegalStateException("Role ID is already set");
        }
        this.id = id;
    }

    // Domain events management
    private void addDomainEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    // Domain Events
    @Getter
    public static class RoleCreatedEvent extends DomainEvent {
        private final String roleName;

        public RoleCreatedEvent(String roleName, Instant occurredOn) {
            super(occurredOn);
            this.roleName = roleName;
        }
    }

    @Getter
    public static class PermissionGrantedEvent extends DomainEvent {
        private final Long roleId;
        private final Long permissionId;

        public PermissionGrantedEvent(Long roleId, Long permissionId, Instant occurredOn) {
            super(occurredOn);
            this.roleId = roleId;
            this.permissionId = permissionId;
        }
    }

    @Getter
    public static class PermissionRevokedEvent extends DomainEvent {
        private final Long roleId;
        private final Long permissionId;

        public PermissionRevokedEvent(Long roleId, Long permissionId, Instant occurredOn) {
            super(occurredOn);
            this.roleId = roleId;
            this.permissionId = permissionId;
        }
    }
    
}
