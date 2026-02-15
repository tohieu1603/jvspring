package com.example.auth_service.domain.repository;

import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.Email;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.model.user.valueobject.Username;

import java.util.Optional;

/**
 * Domain Repository Interface for User Aggregate
 * Defines the contract for User persistence without exposing implementation details
 */
public interface UserRepository {

    /**
     * Save a user (insert or update)
     */
    User save(User user);

    /**
     * Find user by ID
     */
    Optional<User> findById(UserId userId);

    /**
     * Find user by username
     */
    Optional<User> findByUsername(Username username);

    /**
     * Find user by email
     */
    Optional<User> findByEmail(Email email);

    /**
     * Check if username exists
     */
    boolean existsByUsername(Username username);

    /**
     * Check if email exists
     */
    boolean existsByEmail(Email email);

    /**
     * Delete user
     */
    void delete(User user);

    /**
     * Find user by ID with roles loaded (for authorization)
     */
    Optional<User> findByIdWithRoles(UserId userId);

    /**
     * Find user by username with roles loaded (for authentication)
     */
    Optional<User> findByUsernameWithRoles(Username username);
}
