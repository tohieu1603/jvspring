package com.example.order_service.application.common;

/**
 * Query handler — 1 handler xử lý đúng 1 query.
 */
public interface QueryHandler<Q extends Query<R>, R> {
    R handle(Q query);
}
