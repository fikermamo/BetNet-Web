package com.realestate.service.engagement;

import com.realestate.domain.entity.Appointment;
import com.realestate.domain.entity.Inquiry;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.Report;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.domain.enums.InquiryStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.ReportStatus;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.EngagementDtos.AppointmentView;
import com.realestate.presentation.dto.EngagementDtos.CreateAppointmentRequest;
import com.realestate.presentation.dto.EngagementDtos.CreateInquiryRequest;
import com.realestate.presentation.dto.EngagementDtos.CreateReportRequest;
import com.realestate.presentation.dto.EngagementDtos.ResolveReportRequest;
import com.realestate.repository.engagement.AppointmentRepository;
import com.realestate.repository.engagement.AppointmentRepository.AppointmentSummaryRow;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.engagement.InquiryConversationRepository.InquirySummaryRow;
import com.realestate.repository.moderation.ReportRepository;
import com.realestate.repository.moderation.ReportRepository.ReportSummaryRow;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.moderation.ReportService;
import com.realestate.service.property.PropertyVerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InquiryAppointmentModerationTest {

    @Mock private InquiryConversationRepository inquiryRepo;
    @Mock private AppointmentRepository appointmentRepo;
    @Mock private ReportRepository reportRepo;
    @Mock private PropertyRepository propertyRepo;
    @Mock private UserRepository userRepo;
    @Mock private PropertyVerificationService propertyVerificationService;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    private InquiryService inquiryService;
    private AppointmentService appointmentService;
    private ReportService reportService;

    @BeforeEach
    void setUp() {
        inquiryService = new InquiryService(inquiryRepo, propertyRepo, notificationService, auditService);
        appointmentService = new AppointmentService(appointmentRepo, inquiryRepo, notificationService, auditService);
        reportService = new ReportService(
                reportRepo, propertyRepo, userRepo, propertyVerificationService, notificationService, auditService);
    }

    @Test
    void inquiryRejectsOwnerAndEnforcesParticipantIsolation() {
        UUID buyerId = UUID.randomUUID();
        UUID sellerOwnerId = UUID.randomUUID();
        UUID outsiderId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        Instant now = Instant.now();

        Property prop = new Property(
                propertyId, sellerId, "Bole Residence", "Verified home description text cleanly.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("8500000"), "ETB",
                3, 2, new BigDecimal("200"), "sqm", null, null, "Ethiopia", "Addis Ababa",
                "Addis Ababa", null, null, null, null, null, null, ListingStatus.PUBLISHED, now, now);
        PropertySummaryRow propRow = new PropertySummaryRow(
                prop, sellerOwnerId, "Seller Co", "Seller", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.APPROVED, false);

        when(propertyRepo.findPublicSummaryById(propertyId)).thenReturn(Optional.of(propRow));

        assertThatThrownBy(() -> inquiryService.createInquiry(sellerOwnerId,
                new CreateInquiryRequest(propertyId, "Self", "Can I ask myself?")))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("your own property");

        InquirySummaryRow inqRow = new InquirySummaryRow(
                new Inquiry(UUID.randomUUID(), buyerId, sellerId, propertyId, "Subj", InquiryStatus.NEW, now, now),
                conversationId, "Bole Residence", "Addis Ababa", "Buyer", "Seller", sellerOwnerId);
        when(inquiryRepo.findByConversationId(conversationId)).thenReturn(Optional.of(inqRow));

        assertThatThrownBy(() -> inquiryService.getConversationDetail(outsiderId, conversationId))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void appointmentValidatesTimeWindowAndRecordsCancellationActor() {
        UUID buyerId = UUID.randomUUID();
        UUID sellerOwnerId = UUID.randomUUID();
        UUID inquiryId = UUID.randomUUID();
        UUID apptId = UUID.randomUUID();
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS);

        assertThatThrownBy(() -> appointmentService.requestViewing(buyerId,
                new CreateAppointmentRequest(inquiryId, start, start.minusSeconds(60), "Gate", null)))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("end time must be after start time");

        Appointment appt = new Appointment(
                apptId, inquiryId, start, start.plusSeconds(3600), AppointmentStatus.REQUESTED,
                "Gate", null, null, Instant.now(), Instant.now());
        AppointmentSummaryRow row = new AppointmentSummaryRow(
                appt, UUID.randomUUID(), "House", "Addis Ababa", buyerId, "Buyer", sellerOwnerId, "Seller");
        when(appointmentRepo.findById(apptId)).thenReturn(Optional.of(row), Optional.of(new AppointmentSummaryRow(
                new Appointment(apptId, inquiryId, start, start.plusSeconds(3600), AppointmentStatus.CANCELLED,
                        "Gate", null, buyerId, Instant.now(), Instant.now()),
                UUID.randomUUID(), "House", "Addis Ababa", buyerId, "Buyer", sellerOwnerId, "Seller")));

        AppointmentView cancelled = appointmentService.cancel(buyerId, apptId);
        assertThat(cancelled.appointmentStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        assertThat(cancelled.cancelledByUserId()).isEqualTo(buyerId);
    }

    @Test
    void reportRequiresTargetAndCanSuspendPropertyOnResolution() {
        UUID reporterId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        UUID reportId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        Instant now = Instant.now();

        assertThatThrownBy(() -> reportService.submitReport(reporterId,
                new CreateReportRequest(null, null, "Spam", "Details are at least ten chars.")))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("either a property or a user");

        Report report = new Report(
                reportId, reporterId, propertyId, null, "Misleading",
                "Details", ReportStatus.PENDING, null, null, now, now);
        ReportSummaryRow row = new ReportSummaryRow(report, "Reporter", "Suspicious Villa", null);
        when(reportRepo.findById(reportId)).thenReturn(Optional.of(row));

        reportService.resolveReport(reviewerId, reportId,
                new ResolveReportRequest(ReportStatus.RESOLVED, "Confirmed duplicate fraudulent listing", true));

        verify(propertyVerificationService).updateAdminListingStatus(
                eq(reviewerId), eq(propertyId), eq(ListingStatus.SUSPENDED), any());
    }
}
