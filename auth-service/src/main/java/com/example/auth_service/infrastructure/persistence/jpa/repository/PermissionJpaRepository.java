package com.example.auth_service.infrastructure.persistence.jpa.repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.auth_service.infrastructure.persistence.jpa.entity.PermissionJpaEntity;

@Repository
public interface PermissionJpaRepository extends JpaRepository<PermissionJpaEntity, Long> {

    Optional<PermissionJpaEntity> findByName(String name);

    List<PermissionJpaEntity> findByIdIn(Set<Long> ids);

    List<PermissionJpaEntity> findByResource(String resource);

    List<PermissionJpaEntity> findByAction(String action);


    Optional<PermissionJpaEntity> findByResourceAndAction(String resource, String action);

    boolean existsByName(String name);
}
