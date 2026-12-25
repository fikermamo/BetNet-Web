package com.realestate.presentation.dto;

import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
            String fullName,
            @Email(message = "Enter a valid email address")
            String email,
            @Size(max = 30, message = "Phone number is too long")
            String phone
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Current password is required")
            String currentPassword,
            @NotBlank(message = "New password is required")
            @Size(min = 8, max = 128, message = "Password must be at least 8 characters")
            String newPassword
    ) {
    }

    public record PublicUserView(
            UUID id,
            String fullName,
            boolean verifiedSeller,
            String sellerDisplayName,
            SellerType sellerType,
            VerificationStatus sellerVerificationStatus,
            String bio
    ) {
    }

    public record UpdateAccountStatusRequest(
            @NotNull(message = "Account status is required")
            AccountStatus accountStatus,
            @Size(max = 500, message = "Reason cannot exceed 500 characters")
            String reason
    ) {
    }

    public record AssignRoleRequest(
            @NotNull(message = "Role is required")
            RoleName role
    ) {
    }
}
