# Phase 03: Update JwtAuthenticationFilter + AuthenticatedUser

## Overview
- **Priority:** High | **Status:** Pending

## Files to Modify
- `common-lib/.../security/AuthenticatedUser.java` — add permissions field
- `common-lib/.../security/JwtAuthenticationFilter.java` — resolve permissions via cache

## Steps
1. Add `permissions` field + `hasPermission()` to AuthenticatedUser
2. Update JwtAuthenticationFilter:
   - Add optional `RolePermissionCacheService` dependency (null-safe)
   - After extracting roles from JWT, call cache service to resolve permissions
   - Add permissions as `SimpleGrantedAuthority` (with "PERM_" prefix or raw)
   - Fallback: if cache service null or fails, only set role authorities
3. Keep backward compatible — services without cache service still work (roles only)

## Success Criteria
- AuthenticatedUser has permissions field
- Filter resolves permissions from cache when available
- Graceful fallback when cache unavailable
