package com.realestate.presentation.api;

import com.realestate.domain.entity.AuditLogEntry;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.RoleName;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.AuthDtos.UserAccountView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.UserDtos.AssignRoleRequest;
import com.realestate.presentation.dto.UserDtos.UpdateAccountStatusRequest;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.user.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminUserApiController {

    private final UserService userService;
    private final AuditLogRepository auditLogRepository;

    public AdminUserApiController(UserService userService, AuditLogRepository auditLogRepository) {
        this.userService = userService;
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('PERM_MANAGE_USERS')")
    public ResponseEntity<ApiResponse<PagedResponse<UserAccountView>>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Users retrieved",
                userService.listUsersForAdmin(search, role, status, page, size)));
    }

    @PatchMapping("/users/{userId}/status")
    @PreAuthorize("hasAuthority('PERM_MANAGE_USERS')")
    public ResponseEntity<ApiResponse<UserAccountView>> updateUserStatus(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateAccountStatusRequest request) {
        UserAccountView updated = userService.updateAccountStatus(
                admin.getUserId(), userId, request.accountStatus(), request.reason());
        return ResponseEntity.ok(ApiResponse.ok("User status updated", updated));
    }

    @PostMapping("/users/{userId:[0-9a-fA-F\\-]{36}}/roles")
    @PreAuthorize("hasAuthority('PERM_MANAGE_USERS')")
    public ResponseEntity<ApiResponse<UserAccountView>> assignRole(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID userId,
            @Valid @RequestBody AssignRoleRequest request) {
        UserAccountView updated = userService.assignRole(admin.getUserId(), userId, request.role());
        return ResponseEntity.ok(ApiResponse.ok("Role assigned to user", updated));
    }

    @DeleteMapping("/users/{userId:[0-9a-fA-F\\-]{36}}/roles/{roleName}")
    @PreAuthorize("hasAuthority('PERM_MANAGE_USERS')")
    public ResponseEntity<ApiResponse<UserAccountView>> revokeRole(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID userId,
            @PathVariable RoleName roleName) {
        UserAccountView updated = userService.revokeRole(admin.getUserId(), userId, roleName);
        return ResponseEntity.ok(ApiResponse.ok("Role revoked from user", updated));
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAuthority('PERM_VIEW_AUDIT_LOGS')")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLogEntry>>> listAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<AuditLogEntry> items = auditLogRepository.findRecent(safePage, safeSize);
        long total = auditLogRepository.countAll();
        return ResponseEntity.ok(ApiResponse.ok("Audit logs retrieved",
                PagedResponse.of(items, safePage, safeSize, total)));
    }
}
