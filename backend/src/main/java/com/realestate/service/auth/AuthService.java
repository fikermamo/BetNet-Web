package com.realestate.service.auth;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.EmailVerificationToken;
import com.realestate.domain.entity.PasswordResetToken;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RegistrationRoleOption;
import com.realestate.domain.enums.RoleName;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.AuthDtos.RegisterRequest;
import com.realestate.presentation.dto.AuthDtos.RegistrationResultView;
import com.realestate.presentation.dto.AuthDtos.UserAccountView;
import com.realestate.repository.user.EmailVerificationTokenRepository;
import com.realestate.repository.user.PasswordResetTokenRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AuthService {

    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(30);
    private static final Duration EMAIL_VERIFY_TTL = Duration.ofHours(24);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetNotifier passwordResetNotifier;
    private final EmailVerificationNotifier emailVerificationNotifier;
    private final AppProperties appProperties;
    private final AuditService auditService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordResetTokenRepository resetTokenRepository,
                       EmailVerificationTokenRepository emailVerificationTokenRepository,
                       PasswordEncoder passwordEncoder,
                       PasswordResetNotifier passwordResetNotifier,
                       EmailVerificationNotifier emailVerificationNotifier,
                       AppProperties appProperties,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetNotifier = passwordResetNotifier;
        this.emailVerificationNotifier = emailVerificationNotifier;
        this.appProperties = appProperties;
        this.auditService = auditService;
    }

    @Transactional
    public UserAccountView register(RegisterRequest request) {
        return registerWithVerification(request).account();
    }

    @Transactional
    public RegistrationResultView registerWithVerification(RegisterRequest request) {
        String fullName = CredentialValidator.validateFullName(request.fullName(), "fullName");
        String email = CredentialValidator.normalizeEmail(request.email());
        String phone = CredentialValidator.normalizePhone(request.phone());
        if (email == null) {
            throw AppException.badRequest("Please enter a valid email address.", "email");
        }
        CredentialValidator.requireStrongPassword(request.password(), "password");
        if (request.confirmPassword() == null || !request.password().equals(request.confirmPassword())) {
            throw AppException.badRequest("Passwords do not match.", "confirmPassword");
        }

        var existingEmailUser = userRepository.findByEmail(email);
        if (existingEmailUser.isPresent()) {
            if (existingEmailUser.get().accountStatus() == AccountStatus.PENDING_VERIFICATION) {
                userRepository.deletePendingVerificationUser(existingEmailUser.get().id());
            } else {
                throw AppException.conflict("This email address is already registered.", "email");
            }
        }
        if (phone != null) {
            var existingPhoneUser = userRepository.findByPhone(phone);
            if (existingPhoneUser.isPresent()) {
                if (existingPhoneUser.get().accountStatus() == AccountStatus.PENDING_VERIFICATION) {
                    userRepository.deletePendingVerificationUser(existingPhoneUser.get().id());
                } else {
                    throw AppException.conflict("An account with this phone number already exists", "phone");
                }
            }
        }

        RegistrationRoleOption option = request.roleSelection() == null
                ? RegistrationRoleOption.BUYER
                : request.roleSelection();

        Instant now = Instant.now();
        UUID userId = UUID.randomUUID();
        User user = new User(
                userId,
                fullName,
                email,
                phone,
                passwordEncoder.encode(request.password()),
                AccountStatus.PENDING_VERIFICATION,
                null,
                null,
                now,
                now
        );
        userRepository.insert(user);

        if (option == RegistrationRoleOption.BUYER || option == RegistrationRoleOption.BUYER_AND_SELLER) {
            roleRepository.assignRole(userId, RoleName.BUYER, now);
        }
        if (option == RegistrationRoleOption.SELLER || option == RegistrationRoleOption.BUYER_AND_SELLER) {
            roleRepository.assignRole(userId, RoleName.SELLER, now);
        }

        String rawToken = issueEmailVerificationToken(user, now);

        Set<RoleName> roles = roleRepository.findRolesByUserId(userId);
        Set<AdminPermissionCode> permissions = roleRepository.findPermissionsByUserId(userId);
        auditService.record(userId, "USER_REGISTERED", "USER", userId,
                Map.of("roleSelection", option.name()));

        UserAccountView account = new UserAccountView(
                user.id(),
                user.fullName(),
                user.email(),
                user.phone(),
                user.accountStatus(),
                roles,
                permissions,
                user.createdAt()
        );
        String devToken = appProperties.getSellerVerification().isAllowDevVerificationPreview() ? rawToken : null;
        return new RegistrationResultView(account, true, devToken);
    }

    @Transactional
    public UserAccountView verifyEmail(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw AppException.badRequest("Verification token is required", "token");
        }
        Instant now = Instant.now();
        String tokenHash = sha256Hex(rawToken.trim());

        EmailVerificationToken token = emailVerificationTokenRepository.findValidByTokenHash(tokenHash, now)
                .orElseThrow(() -> AppException.badRequest("Invalid or expired email verification token", "token"));

        int updated = emailVerificationTokenRepository.markUsed(token.id(), now);
        if (updated == 0) {
            throw AppException.badRequest("Email verification token has already been used", "token");
        }

        userRepository.markEmailVerified(token.userId(), now);
        auditService.record(token.userId(), "USER_EMAIL_VERIFIED", "USER", token.userId(), Map.of());

        User verified = userRepository.findById(token.userId())
                .orElseThrow(() -> AppException.notFound("User account not found"));
        return new UserAccountView(
                verified.id(),
                verified.fullName(),
                verified.email(),
                verified.phone(),
                verified.accountStatus(),
                roleRepository.findRolesByUserId(verified.id()),
                roleRepository.findPermissionsByUserId(verified.id()),
                verified.createdAt()
        );
    }

    @Transactional
    public String resendEmailVerification(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return null;
        }
        var userOpt = userRepository.findByLoginIdentifier(identifier);
        if (userOpt.isEmpty()) {
            return null;
        }
        User user = userOpt.get();
        if (user.accountStatus() != AccountStatus.PENDING_VERIFICATION) {
            return null;
        }
        Instant now = Instant.now();
        emailVerificationTokenRepository.invalidateUnusedForUser(user.id(), now);
        String rawToken = issueEmailVerificationToken(user, now);
        return appProperties.getSellerVerification().isAllowDevVerificationPreview() ? rawToken : null;
    }

    private String issueEmailVerificationToken(User user, Instant now) {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        String tokenHash = sha256Hex(rawToken);
        emailVerificationTokenRepository.insert(new EmailVerificationToken(
                UUID.randomUUID(),
                user.id(),
                tokenHash,
                now.plus(EMAIL_VERIFY_TTL),
                null,
                now,
                0,
                5
        ));
        emailVerificationNotifier.notifyVerificationRequested(user, rawToken);
        auditService.record(user.id(), "USER_EMAIL_VERIFICATION_SENT", "USER", user.id(), Map.of());
        return rawToken;
    }

    @Transactional
    public void requestPasswordReset(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            return;
        }
        userRepository.findByLoginIdentifier(identifier).ifPresent(user -> {
            if (user.accountStatus() == AccountStatus.SUSPENDED
                    || user.accountStatus() == AccountStatus.DEACTIVATED) {
                return;
            }
            Instant now = Instant.now();
            resetTokenRepository.invalidateUnusedForUser(user.id(), now);

            byte[] randomBytes = new byte[32];
            SECURE_RANDOM.nextBytes(randomBytes);
            String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
            String tokenHash = sha256Hex(rawToken);

            resetTokenRepository.insert(new PasswordResetToken(
                    UUID.randomUUID(),
                    user.id(),
                    tokenHash,
                    now.plus(RESET_TOKEN_TTL),
                    null,
                    now
            ));
            passwordResetNotifier.notifyResetRequested(user, rawToken);
            auditService.record(user.id(), "PASSWORD_RESET_REQUESTED", "USER", user.id(), Map.of());
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        if (rawToken == null || rawToken.isBlank()) {
            throw AppException.badRequest("Reset token is required", "token");
        }
        CredentialValidator.requireStrongPassword(newPassword, "newPassword");
        Instant now = Instant.now();
        String tokenHash = sha256Hex(rawToken.trim());

        PasswordResetToken token = resetTokenRepository.findValidByTokenHash(tokenHash, now)
                .orElseThrow(() -> AppException.badRequest("Invalid or expired password reset token", "token"));

        int updated = resetTokenRepository.markUsed(token.id(), now);
        if (updated == 0) {
            throw AppException.badRequest("Password reset token has already been used", "token");
        }

        userRepository.updatePasswordHash(token.userId(), passwordEncoder.encode(newPassword), now);
        auditService.record(token.userId(), "PASSWORD_RESET_COMPLETED", "USER", token.userId(), Map.of());
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
