package com.example.auth_service.domain.repository;

import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.valueobject.RoleId;
import com.example.auth_service.domain.model.role.valueobject.RoleName;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Domain Repository Interface for Role Aggregate
 */
public interface RoleRepository {

    /**
     * Save a role (insert or update)
     */
    Role save(Role role);

    /**
     * Find role by ID
     */
    Optional<Role> findById(RoleId roleId);

    /**
     * Find role by name
     */
    Optional<Role> findByName(RoleName roleName);

    /**
     * Find multiple roles by IDs
     */
    List<Role> findByIdIn(Set<RoleId> roleIds);

    /**
     * Find role with permissions loaded
     */
    Optional<Role> findByIdWithPermissions(RoleId roleId);

    /**
     * Find role by name with permissions loaded
     */
    Optional<Role> findByNameWithPermissions(RoleName roleName);

    /**
     * Check if role name exists
     */
    boolean existsByName(RoleName roleName);

    /**
     * Delete role
     */
    void delete(Role role);

    /**
     * Find all roles
     */
    List<Role> findAll();
}
