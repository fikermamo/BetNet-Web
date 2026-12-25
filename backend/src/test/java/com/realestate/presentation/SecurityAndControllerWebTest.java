package com.realestate.presentation;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;
import com.realestate.presentation.api.AdminUserApiController;
import com.realestate.presentation.api.AuthApiController;
import com.realestate.presentation.api.SellerVerificationApiController;
import com.realestate.presentation.api.UserApiController;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.security.AuthRateLimiter;
import com.realestate.security.AuthenticatedUser;
import com.realestate.security.MarketplaceUserDetailsService;
import com.realestate.security.SecurityConfig;
import com.realestate.service.auth.AuthService;
import com.realestate.service.property.PropertyService;
import com.realestate.service.seller.SellerService;
import com.realestate.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthApiController.class,
        UserApiController.class,
        SellerVerificationApiController.class,
        AdminUserApiController.class
})
@Import({SecurityConfig.class, AuthRateLimiter.class})
class SecurityAndControllerWebTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private AuthService authService;
    @MockitoBean private UserService userService;
    @MockitoBean private SellerService sellerService;
    @MockitoBean private PropertyService propertyService;
    @MockitoBean private AuditLogRepository auditLogRepository;
    @MockitoBean private MarketplaceUserDetailsService userDetailsService;

    private AuthenticatedUser principalWith(Set<RoleName> roles, Set<AdminPermissionCode> perms) {
        User u = new User(UUID.randomUUID(), "Test User", "test@example.com", null,
                "hash", AccountStatus.ACTIVE, null, null, Instant.now(), Instant.now());
        return new AuthenticatedUser(u, roles, perms);
    }

    @Test
    void unauthenticatedApiCallsReturn401JsonWithoutRedirect() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void csrfTokenIsRequiredForStateChangingApiPosts() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Test\",\"email\":\"a@b.com\",\"password\":\"Pass1234\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminWithoutManageUsersPermissionCannotListUsers() throws Exception {
        AuthenticatedUser reviewOnlyAdmin = principalWith(
                Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.REVIEW_SELLER));

        mockMvc.perform(get("/api/v1/admin/users").with(user(reviewOnlyAdmin)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminWithManageUsersPermissionCanListUsersAndBuyerCannotReviewSeller() throws Exception {
        AuthenticatedUser userAdmin = principalWith(
                Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_USERS));
        when(userService.listUsersForAdmin(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PagedResponse.of(List.of(), 0, 10, 0));

        mockMvc.perform(get("/api/v1/admin/users").with(user(userAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        AuthenticatedUser buyer = principalWith(Set.of(RoleName.BUYER), Set.of());
        mockMvc.perform(patch("/api/v1/seller-verifications/" + UUID.randomUUID() + "/decision")
                        .with(user(buyer))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVED\",\"reviewNotes\":\"ok\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRoleManagementEnforcesManageUsersPermission() throws Exception {
        UUID targetUserId = UUID.randomUUID();
        AuthenticatedUser reviewOnlyAdmin = principalWith(
                Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.REVIEW_SELLER));
        AuthenticatedUser userAdmin = principalWith(
                Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_USERS));

        mockMvc.perform(post("/api/v1/admin/users/" + targetUserId + "/roles")
                        .with(user(reviewOnlyAdmin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"INSPECTOR\"}"))
                .andExpect(status().isForbidden());

        when(userService.assignRole(userAdmin.getUserId(), targetUserId, RoleName.INSPECTOR))
                .thenReturn(new com.realestate.presentation.dto.AuthDtos.UserAccountView(
                        targetUserId, "Inspector", "insp@example.com", null, AccountStatus.ACTIVE,
                        Set.of(RoleName.BUYER, RoleName.INSPECTOR), Set.of(), Instant.now()));

        mockMvc.perform(post("/api/v1/admin/users/" + targetUserId + "/roles")
                        .with(user(userAdmin))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"INSPECTOR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        when(userService.revokeRole(userAdmin.getUserId(), targetUserId, RoleName.INSPECTOR))
                .thenReturn(new com.realestate.presentation.dto.AuthDtos.UserAccountView(
                        targetUserId, "Inspector", "insp@example.com", null, AccountStatus.ACTIVE,
                        Set.of(RoleName.BUYER), Set.of(), Instant.now()));

        mockMvc.perform(delete("/api/v1/admin/users/" + targetUserId + "/roles/INSPECTOR")
                        .with(user(userAdmin))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void registrationVerifyEmailBecomeSellerAndSubmitEndpointsEnforceContracts() throws Exception {
        UUID buyerId = UUID.randomUUID();
        var pendingAccount = new com.realestate.presentation.dto.AuthDtos.UserAccountView(
                buyerId, "New User", "new@example.com", null, AccountStatus.PENDING_VERIFICATION,
                Set.of(RoleName.BUYER), Set.of(), Instant.now());
        when(authService.registerWithVerification(any()))
                .thenReturn(new com.realestate.presentation.dto.AuthDtos.RegistrationResultView(
                        pendingAccount, true, "tok-123"));

        mockMvc.perform(post("/api/v1/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"New User\",\"email\":\"new@example.com\",\"password\":\"Pass1234\",\"confirmPassword\":\"Pass1234\",\"roleSelection\":\"BUYER\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.verificationRequired").value(true))
                .andExpect(jsonPath("$.data.devVerificationToken").value("tok-123"));

        var activeAccount = new com.realestate.presentation.dto.AuthDtos.UserAccountView(
                buyerId, "New User", "new@example.com", null, AccountStatus.ACTIVE,
                Set.of(RoleName.BUYER), Set.of(), Instant.now());
        when(authService.verifyEmail(any())).thenReturn(activeAccount);

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"tok-123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accountStatus").value("ACTIVE"));

        AuthenticatedUser buyer = principalWith(Set.of(RoleName.BUYER), Set.of());
        var upgradedAccount = new com.realestate.presentation.dto.AuthDtos.UserAccountView(
                buyer.getUserId(), "Buyer", "buyer@example.com", null, AccountStatus.ACTIVE,
                Set.of(RoleName.BUYER, RoleName.SELLER), Set.of(), Instant.now());
        when(userService.becomeSeller(buyer.getUserId())).thenReturn(upgradedAccount);

        mockMvc.perform(post("/api/v1/users/me/become-seller")
                        .with(user(buyer))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles.length()").value(2));

        when(sellerService.getAllRequirements()).thenReturn(java.util.Map.of(
                com.realestate.domain.enums.SellerType.COMPANY,
                List.of(com.realestate.domain.enums.DocumentType.NATIONAL_ID,
                        com.realestate.domain.enums.DocumentType.BUSINESS_REGISTRATION)));

        mockMvc.perform(get("/api/v1/seller-verifications/requirements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.COMPANY.length()").value(2));

        AuthenticatedUser seller = principalWith(Set.of(RoleName.SELLER), Set.of());
        when(sellerService.submitVerificationApplication(seller.getUserId()))
                .thenReturn(new com.realestate.presentation.dto.SellerDtos.SellerProfileView(
                        UUID.randomUUID(), seller.getUserId(), com.realestate.domain.enums.SellerType.COMPANY,
                        "Bet Net Co", "Brokerage", "BR-123", "LIC-123",
                        com.realestate.domain.enums.VerificationStatus.PENDING,
                        null, null, Instant.now(), Instant.now()));

        mockMvc.perform(post("/api/v1/seller-verifications/submit")
                        .with(user(seller))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("PENDING"));

        UUID docId = UUID.randomUUID();
        when(sellerService.replaceVerificationDocument(any(), eq(docId), any()))
                .thenReturn(new com.realestate.presentation.dto.SellerDtos.SellerDocumentView(
                        UUID.randomUUID(), UUID.randomUUID(),
                        com.realestate.domain.enums.DocumentType.NATIONAL_ID,
                        "updated.pdf", "application/pdf", 128,
                        com.realestate.domain.enums.VerificationStatus.PENDING,
                        null, Instant.now(), null));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(
                                org.springframework.http.HttpMethod.PUT,
                                "/api/v1/seller-verifications/documents/" + docId)
                        .file(new org.springframework.mock.web.MockMultipartFile(
                                "file", "updated.pdf", "application/pdf", "%PDF-1.7\nhello".getBytes()))
                        .with(user(seller))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.originalFilename").value("updated.pdf"));

        mockMvc.perform(delete("/api/v1/seller-verifications/documents/" + docId)
                        .with(user(seller))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
