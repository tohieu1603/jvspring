package com.example.auth_service.application.common;

/**
 * Interface for Query Handlers
 * Implements single responsibility - one handler per query
 */
public interface QueryHandler<Q extends Query<R>, R> {
    /**
     * Handle the query
     * @param query the query to handle
     * @return the result
     */
    R handle(Q query);
}
