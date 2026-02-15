package com.example.product_service.domain.repository;

import com.example.product_service.domain.model.attribute.Attr;
import com.example.product_service.domain.model.attribute.valueobject.AttrId;

import java.util.List;
import java.util.Optional;

/**
 * Domain repository interface for Attr aggregate.
 */
public interface AttrRepository {

    Attr save(Attr attr);

    Optional<Attr> findById(AttrId id);

    Optional<Attr> findByCode(String code);

    List<Attr> findAll();

    boolean existsById(AttrId id);

    boolean existsByCode(String code);

    void delete(AttrId id);
}
