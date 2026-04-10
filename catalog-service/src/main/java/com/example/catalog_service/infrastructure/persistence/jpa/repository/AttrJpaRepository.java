package com.example.catalog_service.infrastructure.persistence.jpa.repository;

import com.example.catalog_service.infrastructure.persistence.jpa.entity.AttrJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttrJpaRepository extends JpaRepository<AttrJpaEntity, Long> {

    Optional<AttrJpaEntity> findByCode(String code);

    @Query("SELECT a FROM AttrJpaEntity a LEFT JOIN FETCH a.values WHERE a.code = :code")
    Optional<AttrJpaEntity> findByCodeWithValues(@Param("code") String code);

    boolean existsByCode(String code);

    @Query("SELECT a FROM AttrJpaEntity a LEFT JOIN FETCH a.values WHERE a.id = :id")
    Optional<AttrJpaEntity> findByIdWithValues(@Param("id") Long id);

    @Query("SELECT a FROM AttrJpaEntity a LEFT JOIN FETCH a.values ORDER BY a.sortOrder")
    List<AttrJpaEntity> findAllWithValues();

    List<AttrJpaEntity> findByIdIn(List<Long> ids);
}
