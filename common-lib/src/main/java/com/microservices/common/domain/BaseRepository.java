package com.microservices.common.domain;

import java.io.Serializable;
import java.util.List;
import java.util.Optional;

/**
 * Generic repository interface following Repository Pattern.
 * @param <T> entity type
 * @param <ID> identifier type
 */
public interface BaseRepository<T, ID extends Serializable> {

    T save(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    void deleteById(ID id);

    boolean existsById(ID id);

    long count();
}
