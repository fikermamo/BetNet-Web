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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordResetTokenRepository resetTokenRepository;
    @Mock private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock private AuditService auditService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final AtomicReference<String> capturedResetToken = new AtomicReference<>();
    private final AtomicReference<String> capturedEmailToken = new AtomicReference<>();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        PasswordResetNotifier notifier = (user, rawToken) -> capturedResetToken.set(rawToken);
        EmailVerificationNotifier emailNotifier = (user, rawToken) -> capturedEmailToken.set(rawToken);
        authService = new AuthService(
                userRepository, roleRepository, resetTokenRepository, emailVerificationTokenRepository,
                passwordEncoder, notifier, emailNotifier, new AppProperties(), auditService);
    }

    @Test
    void registerAssignsPendingVerificationSelectedRolesAndVerifiesEmailOnce() {
        when(userRepository.findByEmail("sara@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findRolesByUserId(any())).thenReturn(Set.of(RoleName.BUYER, RoleName.SELLER));
        when(roleRepository.findPermissionsByUserId(any())).thenReturn(Set.of());

        RegistrationResultView result = authService.registerWithVerification(new RegisterRequest(
                "Sara Kebede", "Sara@Example.com", null, "StrongPass@9", "StrongPass@9",
                RegistrationRoleOption.BUYER_AND_SELLER));
        UserAccountView created = result.account();

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).insert(userCaptor.capture());
        User persisted = userCaptor.getValue();

        assertThat(persisted.email()).isEqualTo("sara@example.com");
        assertThat(persisted.passwordHash()).isNotEqualTo("StrongPass@9");
        assertThat(passwordEncoder.matches("StrongPass@9", persisted.passwordHash())).isTrue();
        assertThat(persisted.accountStatus()).isEqualTo(AccountStatus.PENDING_VERIFICATION);

        verify(roleRepository).assignRole(eq(persisted.id()), eq(RoleName.BUYER), any());
        verify(roleRepository).assignRole(eq(persisted.id()), eq(RoleName.SELLER), any());
        assertThat(created.roles()).containsExactlyInAnyOrder(RoleName.BUYER, RoleName.SELLER);
        assertThat(result.verificationRequired()).isTrue();
        assertThat(result.devVerificationToken()).isEqualTo(capturedEmailToken.get());

        ArgumentCaptor<EmailVerificationToken> emailTokenCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(emailVerificationTokenRepository).insert(emailTokenCaptor.capture());

        String rawToken = capturedEmailToken.get();
        when(emailVerificationTokenRepository.findValidByTokenHash(eq(AuthService.sha256Hex(rawToken)), any()))
                .thenReturn(Optional.of(emailTokenCaptor.getValue()));
        when(emailVerificationTokenRepository.markUsed(eq(emailTokenCaptor.getValue().id()), any())).thenReturn(1);
        User activated = new User(persisted.id(), persisted.fullName(), persisted.email(), null,
                persisted.passwordHash(), AccountStatus.ACTIVE, Instant.now(), null, persisted.createdAt(), Instant.now());
        when(userRepository.findById(persisted.id())).thenReturn(Optional.of(activated));

        UserAccountView verified = authService.verifyEmail(rawToken);
        verify(userRepository).markEmailVerified(eq(persisted.id()), any());
        assertThat(verified.accountStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void registerSupportsStandaloneSellerRoleAndRejectsPasswordMismatch() {
        when(userRepository.findByEmail("seller@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findRolesByUserId(any())).thenReturn(Set.of(RoleName.SELLER));

        authService.registerWithVerification(new RegisterRequest(
                "Abebe", "seller@example.com", null, "StrongPass@9", "StrongPass@9",
                RegistrationRoleOption.SELLER));
        verify(roleRepository, never()).assignRole(any(), eq(RoleName.BUYER), any());
        verify(roleRepository).assignRole(any(), eq(RoleName.SELLER), any());

        assertThatThrownBy(() -> authService.registerWithVerification(new RegisterRequest(
                "Abebe", "other@example.com", null, "StrongPass@9", "DifferentPass@9",
                RegistrationRoleOption.BUYER)))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Passwords do not match");
    }

    @Test
    void registerRejectsMissingIdentifierAndWeakPassword() {
        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "Abebe", " ", "", "StrongPass@9", false)))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "Abebe", "abebe@example.com", null, "onlyletters", false)))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        verify(userRepository, never()).insert(any());
    }

    @Test
    void registerRejectsDuplicateEmailForVerifiedAccountAndReplacesPendingAccount() {
        User activeUser = new User(UUID.randomUUID(), "Dup User", "dup@example.com", null,
                "hash", AccountStatus.ACTIVE, Instant.now(), null, Instant.now(), Instant.now());
        when(userRepository.findByEmail("dup@example.com")).thenReturn(Optional.of(activeUser));

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "Dup User", "dup@example.com", null, "StrongPass@9", false)))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.CONFLICT);

        UUID stalePendingId = UUID.randomUUID();
        User pendingUser = new User(stalePendingId, "Old Attempt", "pending@example.com", null,
                "hash", AccountStatus.PENDING_VERIFICATION, null, null, Instant.now(), Instant.now());
        when(userRepository.findByEmail("pending@example.com")).thenReturn(Optional.of(pendingUser));
        when(roleRepository.findRolesByUserId(any())).thenReturn(Set.of(RoleName.BUYER));

        authService.registerWithVerification(new RegisterRequest(
                "Fresh Attempt", "pending@example.com", null, "StrongPass@9", "StrongPass@9",
                RegistrationRoleOption.BUYER));
        verify(userRepository).deletePendingVerificationUser(stalePendingId);
        verify(userRepository).insert(any(User.class));
    }

    @Test
    void passwordResetIssuesHashedTokenAndUpdatesPasswordOnce() {
        UUID userId = UUID.randomUUID();
        User activeUser = new User(userId, "Dawit", "dawit@example.com", null,
                passwordEncoder.encode("OldPass@123"), AccountStatus.ACTIVE, null, null, Instant.now(), Instant.now());
        when(userRepository.findByLoginIdentifier("dawit@example.com")).thenReturn(Optional.of(activeUser));

        authService.requestPasswordReset("dawit@example.com");

        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(resetTokenRepository).insert(tokenCaptor.capture());

        String rawToken = capturedResetToken.get();
        assertThat(rawToken).isNotBlank();
        assertThat(tokenCaptor.getValue().tokenHash()).isEqualTo(AuthService.sha256Hex(rawToken));
        assertThat(tokenCaptor.getValue().tokenHash()).isNotEqualTo(rawToken);

        when(resetTokenRepository.findValidByTokenHash(eq(AuthService.sha256Hex(rawToken)), any()))
                .thenReturn(Optional.of(tokenCaptor.getValue()));
        when(resetTokenRepository.markUsed(eq(tokenCaptor.getValue().id()), any())).thenReturn(1);

        authService.resetPassword(rawToken, "NewPass@456");

        ArgumentCaptor<String> hashCaptor = ArgumentCaptor.forClass(String.class);
        verify(userRepository).updatePasswordHash(eq(userId), hashCaptor.capture(), any());
        assertThat(passwordEncoder.matches("NewPass@456", hashCaptor.getValue())).isTrue();
    }

    @Test
    void forgotPasswordDoesNotFailForUnknownAccount() {
        when(userRepository.findByLoginIdentifier("unknown@example.com")).thenReturn(Optional.empty());
        authService.requestPasswordReset("unknown@example.com");
        assertThat(capturedResetToken.get()).isNull();
    }
}
