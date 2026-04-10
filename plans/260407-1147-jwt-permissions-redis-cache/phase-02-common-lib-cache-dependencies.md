# Phase 02: Common-lib Cache Dependencies & RolePermissionCacheService

## Overview
- **Priority:** High | **Status:** Pending

## Files to Modify
- `common-lib/pom.xml` — add Redis + Caffeine deps (optional)
- New: `common-lib/.../security/RolePermissionCacheService.java`

## Steps
1. Add `spring-boot-starter-data-redis` (optional) + `caffeine` to common-lib pom.xml
2. Create `RolePermissionCacheService` interface in common-lib:
   - `List<String> getPermissionsForRoles(List<String> roleNames)`
   - Returns merged unique permissions for given roles
3. This is an interface — each service provides its own implementation
   (auth-service uses DB, other services use Redis+Caffeine)

## Success Criteria
- common-lib compiles with new deps
- Interface defined for permission cache resolution
