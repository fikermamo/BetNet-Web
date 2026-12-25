package com.realestate.service.user;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.RoleName;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.AuthDtos.UserAccountView;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserRoleManagementTest {

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private SellerProfileRepository sellerProfileRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository, roleRepository, sellerProfileRepository, passwordEncoder, auditService);
    }

    @Test
    void adminCanAssignRoleAndCannotRevokeOwnAdminOrLastRole() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        Instant now = Instant.now();
        User target = new User(targetId, "Selam", "selam@example.com", null,
                "hash", AccountStatus.ACTIVE, null, null, now, now);

        when(userRepository.findById(targetId)).thenReturn(Optional.of(target));
        when(roleRepository.findRolesByUserId(targetId)).thenReturn(Set.of(RoleName.BUYER, RoleName.INSPECTOR));
        when(roleRepository.findPermissionsByUserId(targetId)).thenReturn(Set.of());

        UserAccountView updated = userService.assignRole(adminId, targetId, RoleName.INSPECTOR);
        verify(roleRepository).assignRole(eq(targetId), eq(RoleName.INSPECTOR), any());
        assertThat(updated.roles()).contains(RoleName.INSPECTOR);

        assertThatThrownBy(() -> userService.revokeRole(adminId, adminId, RoleName.ADMIN))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("own ADMIN role");

        when(roleRepository.findRolesByUserId(targetId)).thenReturn(Set.of(RoleName.BUYER));
        assertThatThrownBy(() -> userService.revokeRole(adminId, targetId, RoleName.BUYER))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("at least one assigned role");
    }

    @Test
    void activeBuyerCanAddSellerRoleOnSingleAccount() {
        UUID buyerId = UUID.randomUUID();
        Instant now = Instant.now();
        User buyer = new User(buyerId, "Meron", "meron@example.com", null,
                "hash", AccountStatus.ACTIVE, now, null, now, now);

        when(userRepository.findById(buyerId)).thenReturn(Optional.of(buyer));
        when(roleRepository.findRolesByUserId(buyerId)).thenReturn(Set.of(RoleName.BUYER, RoleName.SELLER));
        when(roleRepository.findPermissionsByUserId(buyerId)).thenReturn(Set.of());

        UserAccountView upgraded = userService.becomeSeller(buyerId);
        verify(roleRepository).assignRole(eq(buyerId), eq(RoleName.SELLER), any());
        assertThat(upgraded.roles()).containsExactlyInAnyOrder(RoleName.BUYER, RoleName.SELLER);
    }
}
