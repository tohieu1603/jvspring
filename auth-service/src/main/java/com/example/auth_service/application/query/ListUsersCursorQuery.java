package com.example.auth_service.application.query;

import com.example.auth_service.application.common.Query;
import com.example.auth_service.application.dto.UserDTO;
import com.microservices.common.dto.CursorPage;
import lombok.Value;

/**
 * Query for cursor-based pagination of users.
 * cursor = last seen userId; null or 0 for the first page.
 * size   = page size (clamped between 1 and 100 in the handler).
 */
@Value
public class ListUsersCursorQuery implements Query<CursorPage<UserDTO>> {
    Long cursor;
    int size;
}
