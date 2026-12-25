package com.realestate.presentation;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.RoleName;
import com.realestate.presentation.api.LandAdminCommunicationApiController;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.security.AuthRateLimiter;
import com.realestate.security.AuthenticatedUser;
import com.realestate.security.MarketplaceUserDetailsService;
import com.realestate.security.SecurityConfig;
import com.realestate.service.landadmin.LandAdminCommunicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = LandAdminCommunicationApiController.class)
@Import({SecurityConfig.class, AuthRateLimiter.class})
class LandAdminSecurityWebTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private LandAdminCommunicationService communicationService;
    @MockitoBean private AuditLogRepository auditLogRepository;
    @MockitoBean private MarketplaceUserDetailsService userDetailsService;

    private AuthenticatedUser principal(Set<RoleName> roles, Set<AdminPermissionCode> perms) {
        User u = new User(UUID.randomUUID(), "Test User", "admin@betnet.et", null, "hash",
                AccountStatus.ACTIVE, Instant.now(), null, Instant.now(), Instant.now());
        return new AuthenticatedUser(u, roles, perms);
    }

    @Test
    void landAdminEndpointsRequireReviewPropertyPermission() throws Exception {
        mockMvc.perform(get("/api/v1/land-admin/offices"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/land-admin/offices")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_USERS)))))
                .andExpect(status().isForbidden());

        when(communicationService.listOffices(isNull(), anyBoolean())).thenReturn(List.of());
        mockMvc.perform(get("/api/v1/land-admin/offices")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.REVIEW_PROPERTY)))))
                .andExpect(status().isOk());
    }
}
