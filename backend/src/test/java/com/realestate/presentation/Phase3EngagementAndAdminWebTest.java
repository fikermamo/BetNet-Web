package com.realestate.presentation;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.domain.enums.PaymentStatus;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.presentation.api.AdminOperationsApiController;
import com.realestate.presentation.api.AdminUserApiController;
import com.realestate.presentation.api.AppointmentApiController;
import com.realestate.presentation.api.InquiryAndConversationApiController;
import com.realestate.presentation.api.NotificationApiController;
import com.realestate.presentation.api.PaymentApiController;
import com.realestate.presentation.api.ReportApiController;
import com.realestate.presentation.api.SubscriptionApiController;
import com.realestate.presentation.dto.EngagementDtos.AdminDashboardSummaryView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentDetailView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PlanView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubscriptionView;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.security.AuthRateLimiter;
import com.realestate.security.AuthenticatedUser;
import com.realestate.security.MarketplaceUserDetailsService;
import com.realestate.security.SecurityConfig;
import com.realestate.service.administration.AdminDashboardService;
import com.realestate.service.engagement.AppointmentService;
import com.realestate.service.engagement.InquiryService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.moderation.ReportService;
import com.realestate.service.payment.PaymentService;
import com.realestate.service.subscription.SubscriptionService;
import com.realestate.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = {
        SubscriptionApiController.class,
        PaymentApiController.class,
        InquiryAndConversationApiController.class,
        AppointmentApiController.class,
        NotificationApiController.class,
        ReportApiController.class,
        AdminOperationsApiController.class,
        AdminUserApiController.class
})
@Import({SecurityConfig.class, AuthRateLimiter.class})
class Phase3EngagementAndAdminWebTest {

    @Autowired private MockMvc mockMvc;

    @MockitoBean private SubscriptionService subscriptionService;
    @MockitoBean private PaymentService paymentService;
    @MockitoBean private InquiryService inquiryService;
    @MockitoBean private AppointmentService appointmentService;
    @MockitoBean private NotificationService notificationService;
    @MockitoBean private ReportService reportService;
    @MockitoBean private AdminDashboardService adminDashboardService;
    @MockitoBean private UserService userService;
    @MockitoBean private AuditLogRepository auditLogRepository;
    @MockitoBean private MarketplaceUserDetailsService userDetailsService;

    private AuthenticatedUser principal(Set<RoleName> roles, Set<AdminPermissionCode> perms) {
        User u = new User(UUID.randomUUID(), "Phase3 Member", "p3@example.com", null,
                "hash", AccountStatus.ACTIVE, null, null, Instant.now(), Instant.now());
        return new AuthenticatedUser(u, roles, perms);
    }

    @Test
    void subscriptionPlansArePublicAndProtectedRoutesRequireAuthentication() throws Exception {
        PlanView starter = new PlanView(
                UUID.randomUUID(), "Starter Free", "Free plan", BigDecimal.ZERO, "ETB",
                BillingInterval.FREE, 1, List.of("1 listing"), true);
        when(subscriptionService.listActivePlans()).thenReturn(List.of(starter));

        mockMvc.perform(get("/api/v1/subscriptions/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/v1/inquiries/my")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminPermissionsAndManualPaymentVerificationAreEnforced() throws Exception {
        UUID paymentId = UUID.randomUUID();
        PaymentView pv = new PaymentView(
                paymentId, UUID.randomUUID(), UUID.randomUUID(), "Seller",
                UUID.randomUUID(), new BigDecimal("1500.00"), "ETB", "BANK_TRANSFER",
                "BN-PAY-1", "FT-1", PaymentStatus.SUCCESS, "Seller", new BigDecimal("1500.00"),
                Instant.now(), "FT-1", "receipt.pdf", "application/pdf", 100L,
                Instant.now(), UUID.randomUUID(), "Admin", Instant.now(), null,
                Instant.now(), Instant.now(), Instant.now());

        mockMvc.perform(get("/api/v1/admin/payments")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_REPORTS)))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/payments/" + paymentId + "/verify")
                        .with(user(principal(Set.of(RoleName.BUYER, RoleName.SELLER), Set.of())))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        when(paymentService.listAllForAdmin(any(), anyInt(), anyInt()))
                .thenReturn(PagedResponse.of(List.of(), 0, 25, 0));
        mockMvc.perform(get("/api/v1/admin/payments")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_PAYMENTS)))))
                .andExpect(status().isOk());

        when(paymentService.verifyPayment(any(), eq(paymentId), any()))
                .thenReturn(new PaymentDetailView(pv, List.of(), null));
        mockMvc.perform(post("/api/v1/admin/payments/" + paymentId + "/verify")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of(AdminPermissionCode.MANAGE_PAYMENTS))))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        when(adminDashboardService.getSummary()).thenReturn(
                new AdminDashboardSummaryView(5, 1, 2, 1, 3, 2, 0, 4, BigDecimal.ZERO, 0, 1, 1));
        mockMvc.perform(get("/api/v1/admin/dashboard")
                        .with(user(principal(Set.of(RoleName.ADMIN), Set.of()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").value(5));
    }
}
