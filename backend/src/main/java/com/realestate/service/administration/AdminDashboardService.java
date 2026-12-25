package com.realestate.service.administration;

import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.domain.enums.InspectionResult;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ReportStatus;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.dto.EngagementDtos.AdminDashboardSummaryView;
import com.realestate.presentation.dto.EngagementDtos.AuditLogView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.repository.engagement.AppointmentRepository;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.moderation.ReportRepository;
import com.realestate.repository.payment.PaymentRepository;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.subscription.SubscriptionRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerRepository;
    private final PropertyRepository propertyRepository;
    private final PropertyVerificationRepository propertyVerificationRepository;
    private final PropertyInspectionRepository inspectionRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentRepository paymentRepository;
    private final ReportRepository reportRepository;
    private final InquiryConversationRepository inquiryRepository;
    private final AppointmentRepository appointmentRepository;
    private final AuditLogRepository auditLogRepository;

    public AdminDashboardService(UserRepository userRepository,
                                 SellerProfileRepository sellerRepository,
                                 PropertyRepository propertyRepository,
                                 PropertyVerificationRepository propertyVerificationRepository,
                                 PropertyInspectionRepository inspectionRepository,
                                 SubscriptionRepository subscriptionRepository,
                                 PaymentRepository paymentRepository,
                                 ReportRepository reportRepository,
                                 InquiryConversationRepository inquiryRepository,
                                 AppointmentRepository appointmentRepository,
                                 AuditLogRepository auditLogRepository) {
        this.userRepository = userRepository;
        this.sellerRepository = sellerRepository;
        this.propertyRepository = propertyRepository;
        this.propertyVerificationRepository = propertyVerificationRepository;
        this.inspectionRepository = inspectionRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentRepository = paymentRepository;
        this.reportRepository = reportRepository;
        this.inquiryRepository = inquiryRepository;
        this.appointmentRepository = appointmentRepository;
        this.auditLogRepository = auditLogRepository;
    }

    public AdminDashboardSummaryView getSummary() {
        return new AdminDashboardSummaryView(
                userRepository.countUsers(null, null, null),
                sellerRepository.countSellers(null, VerificationStatus.PENDING, null),
                propertyVerificationRepository.countQueue(null, VerificationStatus.PENDING),
                inspectionRepository.countAllForAdmin(InspectionResult.PENDING),
                propertyRepository.countAdminListings(null, null, ListingStatus.PUBLISHED),
                subscriptionRepository.countAllForAdmin(SubscriptionStatus.ACTIVE),
                subscriptionRepository.countAllForAdmin(SubscriptionStatus.GRACE_PERIOD),
                paymentRepository.countAllForAdmin(null),
                paymentRepository.sumConfirmedRevenue(),
                reportRepository.countAllForAdmin(ReportStatus.PENDING),
                inquiryRepository.countAllForAdmin(null),
                appointmentRepository.countAllForAdmin(AppointmentStatus.REQUESTED)
        );
    }

    public PagedResponse<AuditLogView> listAuditLogs(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<AuditLogView> items = auditLogRepository.findRecent(safePage, safeSize).stream()
                .map(entry -> new AuditLogView(
                        entry.id(),
                        entry.actorId(),
                        entry.action(),
                        entry.entityType(),
                        entry.entityId(),
                        entry.metadataJson(),
                        entry.createdAt()))
                .toList();
        return PagedResponse.of(items, safePage, safeSize, auditLogRepository.countAll());
    }
}
