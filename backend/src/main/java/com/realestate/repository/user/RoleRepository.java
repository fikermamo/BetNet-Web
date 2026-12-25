package com.realestate.repository.user;

import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public interface RoleRepository {

    Set<RoleName> findRolesByUserId(UUID userId);

    Set<AdminPermissionCode> findPermissionsByUserId(UUID userId);

    void assignRole(UUID userId, RoleName roleName, Instant assignedAt);

    int removeRole(UUID userId, RoleName roleName);
}
