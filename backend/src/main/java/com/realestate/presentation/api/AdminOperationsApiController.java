package com.realestate.presentation.api;

import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.domain.enums.InquiryStatus;
import com.realestate.domain.enums.NotificationType;
import com.realestate.domain.enums.PaymentStatus;
import com.realestate.domain.enums.ReportStatus;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.presentation.dto.ApiResponse;
import com.realestate.presentation.dto.EngagementDtos.AdminDashboardSummaryView;
import com.realestate.presentation.dto.EngagementDtos.AdminNotificationView;
import com.realestate.presentation.dto.EngagementDtos.AppointmentView;
import com.realestate.presentation.dto.EngagementDtos.InquiryView;
import com.realestate.presentation.dto.EngagementDtos.ReportView;
import com.realestate.presentation.dto.EngagementDtos.ResolveReportRequest;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.AdminRejectPaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.AdminVerifyPaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.BankAccountConfigView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.CreateOrUpdatePlanRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentDetailView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PlanView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubscriptionView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.UpdateBankAccountRequest;
import com.realestate.security.AuthenticatedUser;
import com.realestate.service.administration.AdminDashboardService;
import com.realestate.service.engagement.AppointmentService;
import com.realestate.service.engagement.InquiryService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.moderation.ReportService;
import com.realestate.service.payment.PaymentService;
import com.realestate.service.subscription.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOperationsApiController {

    private final AdminDashboardService dashboardService;
    private final SubscriptionService subscriptionService;
    private final PaymentService paymentService;
    private final ReportService reportService;
    private final InquiryService inquiryService;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;

    public AdminOperationsApiController(AdminDashboardService dashboardService,
                                        SubscriptionService subscriptionService,
                                        PaymentService paymentService,
                                        ReportService reportService,
                                        InquiryService inquiryService,
                                        AppointmentService appointmentService,
                                        NotificationService notificationService) {
        this.dashboardService = dashboardService;
        this.subscriptionService = subscriptionService;
        this.paymentService = paymentService;
        this.reportService = reportService;
        this.inquiryService = inquiryService;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminDashboardSummaryView>> dashboardSummary() {
        return ResponseEntity.ok(ApiResponse.ok("Dashboard metrics retrieved", dashboardService.getSummary()));
    }

    @GetMapping("/plans")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<List<PlanView>>> listAllPlans() {
        return ResponseEntity.ok(ApiResponse.ok("All subscription plans retrieved", subscriptionService.listAllPlansForAdmin()));
    }

    @PostMapping("/plans")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<PlanView>> createPlan(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody CreateOrUpdatePlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Subscription plan created", subscriptionService.createPlan(admin.getUserId(), request)));
    }

    @PutMapping("/plans/{planId:[0-9a-fA-F\\-]{36}}")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<PlanView>> updatePlan(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID planId,
            @Valid @RequestBody CreateOrUpdatePlanRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Subscription plan updated",
                subscriptionService.updatePlan(admin.getUserId(), planId, request)));
    }

    @GetMapping("/subscriptions")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<PagedResponse<SubscriptionView>>> listSubscriptions(
            @RequestParam(required = false) SubscriptionStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Subscriptions retrieved",
                subscriptionService.listAllForAdmin(status, page, size)));
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentView>>> listPayments(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Payments retrieved",
                paymentService.listAllForAdmin(status, page, size)));
    }

    @PostMapping("/payments/{paymentId:[0-9a-fA-F\\-]{36}}/verify")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<PaymentDetailView>> verifyPayment(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID paymentId,
            @RequestBody(required = false) AdminVerifyPaymentRequest request) {
        String notes = request == null ? null : request.notes();
        return ResponseEntity.ok(ApiResponse.ok("Payment verified and subscription activated",
                paymentService.verifyPayment(admin.getUserId(), paymentId, notes)));
    }

    @PostMapping("/payments/{paymentId:[0-9a-fA-F\\-]{36}}/reject")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<PaymentDetailView>> rejectPayment(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID paymentId,
            @Valid @RequestBody AdminRejectPaymentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Payment rejected",
                paymentService.rejectPayment(admin.getUserId(), paymentId, request.reason())));
    }

    @GetMapping("/bank-account")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<BankAccountConfigView>> getBankAccount() {
        return ResponseEntity.ok(ApiResponse.ok("Bank account configuration retrieved",
                paymentService.getLatestBankAccountForAdmin().orElse(null)));
    }

    @PutMapping("/bank-account")
    @PreAuthorize("hasAuthority('PERM_MANAGE_PAYMENTS')")
    public ResponseEntity<ApiResponse<BankAccountConfigView>> upsertBankAccount(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody UpdateBankAccountRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Bank account configuration saved",
                paymentService.upsertBankAccount(admin.getUserId(), request)));
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAuthority('PERM_MANAGE_REPORTS')")
    public ResponseEntity<ApiResponse<PagedResponse<ReportView>>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Moderation reports retrieved",
                reportService.listAllForAdmin(status, page, size)));
    }

    @PatchMapping("/reports/{reportId:[0-9a-fA-F\\-]{36}}/resolve")
    @PreAuthorize("hasAuthority('PERM_MANAGE_REPORTS')")
    public ResponseEntity<ApiResponse<ReportView>> resolveReport(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @PathVariable UUID reportId,
            @Valid @RequestBody ResolveReportRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Moderation report resolved",
                reportService.resolveReport(admin.getUserId(), reportId, request)));
    }

    @GetMapping("/inquiries")
    @PreAuthorize("hasAuthority('PERM_MANAGE_REPORTS')")
    public ResponseEntity<ApiResponse<PagedResponse<InquiryView>>> listInquiries(
            @RequestParam(required = false) InquiryStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Platform inquiries retrieved",
                inquiryService.listAllForAdmin(status, page, size)));
    }

    @GetMapping("/appointments")
    @PreAuthorize("hasAuthority('PERM_MANAGE_REPORTS')")
    public ResponseEntity<ApiResponse<PagedResponse<AppointmentView>>> listAppointments(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("Platform appointments retrieved",
                appointmentService.listAllForAdmin(status, page, size)));
    }

    @GetMapping("/notifications")
    @PreAuthorize("hasAuthority('PERM_MANAGE_REPORTS')")
    public ResponseEntity<ApiResponse<PagedResponse<AdminNotificationView>>> listNotifications(
            @RequestParam(required = false) NotificationType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok("System notifications retrieved",
                notificationService.listAllForAdmin(type, page, size)));
    }
}
