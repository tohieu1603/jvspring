package com.example.auth_service.infrastructure.persistence.jpa.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.auth_service.infrastructure.persistence.jpa.entity.UserJpaEntity;

/**
 * Spring Data JPA Repository for UserJpaEntity
 */
@Repository
public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByUsername(String username);

    Optional<UserJpaEntity> findByEmail(String email);

    @Query("SELECT u FROM UserJpaEntity u LEFT JOIN FETCH u.roles WHERE u.email = :email")
    Optional<UserJpaEntity> findByEmailWithRoles(@Param("email") String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM UserJpaEntity u LEFT JOIN FETCH u.roles WHERE u.id = :id")
    Optional<UserJpaEntity> findByIdWithRoles(@Param("id") Long id);

    @Query("SELECT u FROM UserJpaEntity u LEFT JOIN FETCH u.roles WHERE u.username = :username")
    Optional<UserJpaEntity> findByUsernameWithRoles(@Param("username") String username);

    /**
     * Cursor pagination step 1: fetch user ids with id > cursor, ordered by id ASC.
     * Pass {@code Pageable.ofSize(n)} to limit rows.
     */
    @Query("SELECT u.id FROM UserJpaEntity u WHERE u.id > :cursor ORDER BY u.id ASC")
    List<Long> findIdsAfterCursor(@Param("cursor") Long cursor, Pageable pageable);

    /**
     * Cursor pagination step 2: fetch users with roles to avoid N+1.
     */
    @Query("SELECT DISTINCT u FROM UserJpaEntity u LEFT JOIN FETCH u.roles WHERE u.id IN :ids ORDER BY u.id ASC")
    List<UserJpaEntity> findAllByIdInWithRoles(@Param("ids") List<Long> ids);
}
