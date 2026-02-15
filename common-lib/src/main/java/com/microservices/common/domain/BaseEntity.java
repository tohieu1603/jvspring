package com.microservices.common.domain;

import java.io.Serializable;

/**
 * Base interface for all domain entities.
 * @param <ID> the type of entity identifier
 */
public interface BaseEntity<ID extends Serializable> {
    ID getId();
}
