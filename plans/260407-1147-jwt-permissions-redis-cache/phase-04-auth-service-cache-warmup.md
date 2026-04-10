# Phase 04: Auth-service Cache Warm-up & API Endpoint

## Overview
- **Priority:** High | **Status:** Pending

## Files to Create/Modify
- New: `auth-service/.../infrastructure/security/RolePermissionCacheWarmup.java`
- New: `auth-service/.../interfaces/rest/RolePermissionController.java`

## Steps
1. Create RolePermissionCacheWarmup:
   - @EventListener(ApplicationReadyEvent.class) — load all roles→permissions from DB, write to Redis
   - Redis key: `role_permissions:{roleName}` → JSON array of permission names
   - TTL: 5 minutes (auto-refresh on next access)
2. Create API endpoint: GET /api/auth/roles/{roleName}/permissions
   - Returns list of permission names for a role
   - Used by other services on cache miss
3. Add cache invalidation when role permissions change (listen to domain events)

## Success Criteria
- Redis populated on auth-service startup
- API endpoint returns permissions for a role
- Cache invalidated on permission changes
