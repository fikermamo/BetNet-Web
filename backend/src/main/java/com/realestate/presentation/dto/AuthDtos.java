package com.realestate.presentation.dto;

import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RegistrationRoleOption;
import com.realestate.domain.enums.RoleName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
            String fullName,
            @NotBlank(message = "Email address is required")
            @Email(message = "Enter a valid email address")
            String email,
            @Size(max = 30, message = "Phone number is too long")
            String phone,
            @NotBlank(message = "Password is required")
            @Size(min = 8, max = 128, message = "Password must be at least 8 characters")
            String password,
            @NotBlank(message = "Password confirmation is required")
            String confirmPassword,
            RegistrationRoleOption roleSelection
    ) {
        public RegisterRequest(String fullName,
                               String email,
                               String phone,
                               String password,
                               boolean registerAsSeller) {
            this(fullName, email, phone, password, password,
                    registerAsSeller ? RegistrationRoleOption.BUYER_AND_SELLER : RegistrationRoleOption.BUYER);
        }
    }

    public record RegistrationResultView(
            UserAccountView account,
            boolean verificationRequired,
            String devVerificationToken
    ) {
    }

    public record VerifyEmailRequest(
            @NotBlank(message = "Verification token is required")
            String token
    ) {
    }

    public record ResendVerificationRequest(
            @NotBlank(message = "Email or phone is required")
            String identifier
    ) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email or phone is required")
            String identifier,
            @NotBlank(message = "Password is required")
            String password
    ) {
    }

    public record ForgotPasswordRequest(
            @NotBlank(message = "Email or phone is required")
            String identifier
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "Reset token is required")
            String token,
            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 128, message = "Password must be at least 8 characters")
            String newPassword
    ) {
    }

    public record UserAccountView(
            UUID id,
            String fullName,
            String email,
            String phone,
            AccountStatus accountStatus,
            Set<RoleName> roles,
            Set<AdminPermissionCode> permissions,
            Instant createdAt
    ) {
    }
}
