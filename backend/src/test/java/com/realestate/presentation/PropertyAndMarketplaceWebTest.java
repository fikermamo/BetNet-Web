package com.realestate.presentation;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.api.FavoriteApiController;
import com.realestate.presentation.api.InspectionApiController;
import com.realestate.presentation.api.PropertyApiController;
import com.realestate.presentation.api.PropertyVerificationApiController;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PublicSellerCatalogView;
import com.realestate.presentation.dto.PropertyDtos.SellerStatsView;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.security.AuthRateLimiter;
import com.realestate.security.AuthenticatedUser;
import com.realestate.security.MarketplaceUserDetailsService;
import com.realestate.security.SecurityConfig;
import com.realestate.service.property.FavoriteService;
import com.realestate.service.property.InspectionService;
import com.realestate.service.property.PropertyService;
import com.realestate.service.property.PropertyVerificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {
        PropertyApiController.class,
        PropertyVerificationApiController.class,
        InspectionApiController.class,
        FavoriteApiController.class
})
@Import({SecurityConfig.class, AuthRateLimiter.class})
class PropertyAndMarketplaceWebTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private PropertyService propertyService;
    @MockitoBean private PropertyVerificationService verificationService;
    @MockitoBean private InspectionService inspectionService;
    @MockitoBean private FavoriteService favoriteService;
    @MockitoBean private AuditLogRepository auditLogRepository;
    @MockitoBean private MarketplaceUserDetailsService userDetailsService;

    private AuthenticatedUser principal(Set<RoleName> roles, Set<AdminPermissionCode> perms) {
        User u = new User(UUID.randomUUID(), "Test Member", "member@example.com", null,
                "hash", AccountStatus.ACTIVE, null, null, Instant.now(), Instant.now());
        return new AuthenticatedUser(u, roles, perms);
    }

    @Test
    void publicMarketplaceApiReturnsWithoutAuthentication() throws Exception {
        when(propertyService.searchPublicProperties(any(), any(), anyInt(), anyInt()))
                .thenReturn(PagedResponse.of(List.of(), 0, 9, 0));

        mockMvc.perform(get("/api/v1/properties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void favoritesApiRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/favorites"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void propertyVerificationAdminApiEnforcesReviewPropertyPermission() throws Exception {
        mockMvc.perform(get("/api/v1/property-verifications/admin/pending")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_USERS)))))
                .andExpect(status().isForbidden());

        when(verificationService.listQueue(any(), any(), anyInt(), anyInt()))
                .thenReturn(PagedResponse.of(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/v1/property-verifications/admin/pending")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.REVIEW_PROPERTY)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void inspectorCanAccessMyAssignmentsButNotAdminInspectionOverview() throws Exception {
        when(inspectionService.listMyAssignments(any(), any(), anyInt(), anyInt()))
                .thenReturn(PagedResponse.of(List.of(), 0, 20, 0));

        mockMvc.perform(get("/api/v1/inspections/my-assignments")
                        .with(user(principal(Set.of(RoleName.INSPECTOR), Set.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/inspections/admin")
                        .with(user(principal(Set.of(RoleName.INSPECTOR), Set.of()))))
                .andExpect(status().isForbidden());
    }

    @Test
    void parityEndpointsExposePublicCatalogAndProtectedSellerStatsAndEvidence() throws Exception {
        UUID propertyId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID inspectionId = UUID.randomUUID();

        when(propertyService.getSimilarPublicProperties(propertyId, null)).thenReturn(List.of());
        when(propertyService.getPublicSellerCatalog(ownerId, null)).thenReturn(new PublicSellerCatalogView(
                ownerId, "Seller", true, "Seller Co", SellerType.OWNER, "Bio", List.of()));

        mockMvc.perform(get("/api/v1/properties/" + propertyId + "/similar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/properties/sellers/" + ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/properties/seller-stats"))
                .andExpect(status().isUnauthorized());

        AuthenticatedUser seller = principal(Set.of(RoleName.SELLER), Set.of());
        when(propertyService.getSellerStats(seller.getUserId()))
                .thenReturn(new SellerStatsView(4, 2, 1, 1, 0));

        mockMvc.perform(get("/api/v1/properties/seller-stats").with(user(seller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishedProperties").value(2));

        mockMvc.perform(get("/api/v1/inspections/" + inspectionId + "/evidence/0"))
                .andExpect(status().isUnauthorized());

        AuthenticatedUser inspector = principal(Set.of(RoleName.INSPECTOR), Set.of());
        when(inspectionService.loadEvidenceForDownload(inspector.getUserId(), inspector.getPermissions(), inspectionId, 0))
                .thenReturn(new InspectionService.AuthorizedInspectionEvidence(
                        "report.pdf", MediaType.APPLICATION_PDF,
                        new ByteArrayResource("%PDF-1.4 test".getBytes(StandardCharsets.UTF_8))));

        mockMvc.perform(get("/api/v1/inspections/" + inspectionId + "/evidence/0").with(user(inspector)))
                .andExpect(status().isOk());
    }
}
