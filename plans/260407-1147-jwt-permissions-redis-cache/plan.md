# JWT Permissions Redis Cache Refactor

**Date:** 2026-04-07  
**Status:** In Progress  
**Priority:** High

## Summary

Move permissions out of JWT token. Keep only roles in JWT. Resolve permissions via Redis + Caffeine local cache at service level.

## Motivation

- JWT grows too large with many permissions (1000 perms = ~28KB token)
- HTTP header limits (8-16KB) can reject requests
- Permission changes require re-login with current approach
- New approach: near real-time permission updates via cache invalidation

## Architecture

```
JWT: { sub, userId, roles, jti, tokenVersion }  (NO permissions)
Redis: role_permissions:{roleName} → [perm1, perm2, ...]  TTL 5min
Local: Caffeine cache TTL 2min (fallback when Redis down)
```

## Phases

| Phase | Description | Status |
|-------|-------------|--------|
| [Phase 01](phase-01-remove-permissions-from-jwt.md) | Remove permissions from JWT generation | Pending |
| [Phase 02](phase-02-common-lib-cache-dependencies.md) | Add Redis+Caffeine deps & RolePermissionCacheService | Pending |
| [Phase 03](phase-03-update-auth-filter.md) | Update JwtAuthenticationFilter + AuthenticatedUser | Pending |
| [Phase 04](phase-04-auth-service-cache-warmup.md) | Cache warm-up + API endpoint in auth-service | Pending |
| [Phase 05](phase-05-compile-verify.md) | Compile & verify all modules | Pending |
