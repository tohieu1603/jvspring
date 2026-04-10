package com.example.catalog_service.application.query;

/**
 * Query handler interface for CQRS pattern.
 */
public interface QueryHandler<Q extends Query<R>, R> {
    R handle(Q query);
}
