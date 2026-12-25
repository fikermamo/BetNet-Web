package com.realestate.service.user;

import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.AuthDtos.UserAccountView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.UserDtos.ChangePasswordRequest;
import com.realestate.presentation.dto.UserDtos.PublicUserView;
import com.realestate.presentation.dto.UserDtos.UpdateProfileRequest;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.auth.CredentialValidator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       SellerProfileRepository sellerProfileRepository,
                       PasswordEncoder passwordEncoder,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public UserAccountView getAccountView(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("User account not found"));
        return toAccountView(user);
    }

    public PublicUserView getPublicProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .filter(u -> u.accountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> AppException.notFound("User profile not found"));

        Optional<SellerProfile> seller = sellerProfileRepository.findByUserId(userId);
        if (seller.isPresent()) {
            SellerProfile profile = seller.get();
            boolean approved = profile.verificationStatus() == VerificationStatus.APPROVED;
            return new PublicUserView(
                    user.id(),
                    user.fullName(),
                    approved,
                    approved ? profile.displayName() : null,
                    approved ? profile.sellerType() : null,
                    approved ? profile.verificationStatus() : null,
                    approved ? profile.bio() : null
            );
        }
        return new PublicUserView(user.id(), user.fullName(), false, null, null, null, null);
    }

    @Transactional
    public UserAccountView updateProfile(UUID userId, UpdateProfileRequest request) {
        User existing = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("User account not found"));

        String fullName = CredentialValidator.validateFullName(request.fullName(), "fullName");
        String email = CredentialValidator.normalizeEmail(request.email());
        String phone = CredentialValidator.normalizePhone(request.phone());
        CredentialValidator.requireAtLeastOneIdentifier(email, phone);

        if (email != null) {
            userRepository.findByEmail(email)
                    .filter(other -> !other.id().equals(userId))
                    .ifPresent(ignored -> {
                        throw AppException.conflict("Email is already used by another account", "email");
                    });
        }
        if (phone != null) {
            userRepository.findByPhone(phone)
                    .filter(other -> !other.id().equals(userId))
                    .ifPresent(ignored -> {
                        throw AppException.conflict("Phone number is already used by another account", "phone");
                    });
        }

        userRepository.updateProfile(existing.id(), fullName, email, phone, Instant.now());
        auditService.record(userId, "USER_PROFILE_UPDATED", "USER", userId, Map.of());
        return getAccountView(userId);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("User account not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.passwordHash())) {
            throw AppException.badRequest("Current password is incorrect", "currentPassword");
        }
        CredentialValidator.requireStrongPassword(request.newPassword(), "newPassword");
        userRepository.updatePasswordHash(userId, passwordEncoder.encode(request.newPassword()), Instant.now());
        auditService.record(userId, "USER_PASSWORD_CHANGED", "USER", userId, Map.of());
    }

    public PagedResponse<UserAccountView> listUsersForAdmin(String search,
                                                            RoleName role,
                                                            AccountStatus status,
                                                            int page,
                                                            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<UserAccountView> items = userRepository.findUsers(search, role, status, safePage, safeSize)
                .stream()
                .map(this::toAccountView)
                .toList();
        long total = userRepository.countUsers(search, role, status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    @Transactional
    public UserAccountView updateAccountStatus(UUID actorId,
                                               UUID targetUserId,
                                               AccountStatus newStatus,
                                               String reason) {
        if (actorId.equals(targetUserId) && newStatus != AccountStatus.ACTIVE) {
            throw AppException.badRequest("Administrators cannot suspend or deactivate their own active account");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> AppException.notFound("Target user not found"));
        userRepository.updateAccountStatus(target.id(), newStatus, Instant.now());
        auditService.record(actorId, "USER_STATUS_CHANGED", "USER", targetUserId,
                Map.of("newStatus", newStatus.name(), "reason", reason == null ? "" : reason));
        return getAccountView(targetUserId);
    }

    @Transactional
    public UserAccountView assignRole(UUID actorId, UUID targetUserId, RoleName roleName) {
        if (roleName == null) {
            throw AppException.badRequest("Role is required", "role");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> AppException.notFound("Target user not found"));
        roleRepository.assignRole(target.id(), roleName, Instant.now());
        auditService.record(actorId, "USER_ROLE_ASSIGNED", "USER", targetUserId,
                Map.of("role", roleName.name()));
        return getAccountView(targetUserId);
    }

    @Transactional
    public UserAccountView revokeRole(UUID actorId, UUID targetUserId, RoleName roleName) {
        if (roleName == null) {
            throw AppException.badRequest("Role is required", "role");
        }
        if (actorId.equals(targetUserId) && roleName == RoleName.ADMIN) {
            throw AppException.badRequest("Administrators cannot remove their own ADMIN role");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> AppException.notFound("Target user not found"));
        Set<RoleName> current = roleRepository.findRolesByUserId(target.id());
        if (!current.contains(roleName)) {
            return getAccountView(targetUserId);
        }
        if (current.size() <= 1) {
            throw AppException.badRequest("User must retain at least one assigned role");
        }
        roleRepository.removeRole(target.id(), roleName);
        auditService.record(actorId, "USER_ROLE_REVOKED", "USER", targetUserId,
                Map.of("role", roleName.name()));
        return getAccountView(targetUserId);
    }

    @Transactional
    public UserAccountView becomeSeller(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("User account not found"));
        if (user.accountStatus() != AccountStatus.ACTIVE) {
            throw AppException.forbidden("Verify and activate your account before enabling seller access");
        }
        roleRepository.assignRole(user.id(), RoleName.SELLER, Instant.now());
        auditService.record(userId, "USER_BECAME_SELLER", "USER", userId, Map.of());
        return getAccountView(userId);
    }

    private UserAccountView toAccountView(User user) {
        Set<RoleName> roles = roleRepository.findRolesByUserId(user.id());
        Set<AdminPermissionCode> permissions = roleRepository.findPermissionsByUserId(user.id());
        return new UserAccountView(
                user.id(),
                user.fullName(),
                user.email(),
                user.phone(),
                user.accountStatus(),
                roles,
                permissions,
                user.createdAt()
        );
    }
}
