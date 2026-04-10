package com.example.catalog_service.infrastructure.persistence.jpa.repository;

import com.example.catalog_service.infrastructure.persistence.jpa.entity.AttrValJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AttrValJpaRepository extends JpaRepository<AttrValJpaEntity, Long> {

    List<AttrValJpaEntity> findByAttrId(Long attrId);

    List<AttrValJpaEntity> findByIdIn(List<Long> ids);
}
