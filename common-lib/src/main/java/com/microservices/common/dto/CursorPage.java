package com.microservices.common.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Cursor-based pagination response — shared across all services.
 * <p>
 * Unlike offset pagination ({@link PageResponse}), cursor uses the last item's id
 * as the anchor for the next page. Gives O(log n) lookup regardless of page depth
 * and avoids duplicates/gaps when data is inserted during pagination.
 *
 * <p>Usage from caller:
 * <pre>
 * // Page 1
 * GET /api/xxx?size=20
 * // Page 2 — use nextCursor from previous response
 * GET /api/xxx?cursor=20&amp;size=20
 * // Last page when nextCursor == null
 * </pre>
 *
 * @param <T> item type
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CursorPage<T> {

    /** Items in the current page. */
    private List<T> items;

    /** Cursor to request the next page; null when there are no more results. */
    private Long nextCursor;

    /** Whether a next page exists. */
    private boolean hasNext;

    /** Size of the current page. */
    private int size;
}
