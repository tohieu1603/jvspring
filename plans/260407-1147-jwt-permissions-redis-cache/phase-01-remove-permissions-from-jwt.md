# Phase 01: Remove Permissions from JWT

## Overview
- **Priority:** High | **Status:** Pending

## Files to Modify
- `auth-service/.../infrastructure/security/JwtTokenProvider.java`

## Steps
1. Remove `PermissionRepository` dependency from JwtTokenProvider
2. Remove permission loading logic (lines 54-63)
3. Remove `permissions` claim from JWT claims map (lines 73-75)
4. Keep: `sub`, `userId`, `email`, `roles`, `jti`, `tokenVersion`

## Success Criteria
- JWT no longer contains `permissions` claim
- JWT size reduced significantly
- Auth-service compiles without errors
