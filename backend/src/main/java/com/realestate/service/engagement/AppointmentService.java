package com.realestate.service.engagement;

import com.realestate.domain.entity.Appointment;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.AppointmentStatus;
import com.realestate.domain.enums.InquiryStatus;
import com.realestate.domain.enums.NotificationType;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.EngagementDtos.AppointmentView;
import com.realestate.presentation.dto.EngagementDtos.CreateAppointmentRequest;
import com.realestate.presentation.dto.EngagementDtos.RespondAppointmentRequest;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.engagement.AppointmentRepository;
import com.realestate.repository.engagement.AppointmentRepository.AppointmentSummaryRow;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.engagement.InquiryConversationRepository.InquirySummaryRow;
import com.realestate.service.administration.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final InquiryConversationRepository inquiryRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              InquiryConversationRepository inquiryRepository,
                              NotificationService notificationService,
                              AuditService auditService) {
        this.appointmentRepository = appointmentRepository;
        this.inquiryRepository = inquiryRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public AppointmentView requestViewing(UUID buyerId, CreateAppointmentRequest request) {
        if (!request.requestedEndAt().isAfter(request.requestedStartAt())) {
            throw AppException.badRequest("Appointment end time must be after start time", "requestedEndAt");
        }
        InquirySummaryRow inq = inquiryRepository.findInquiryById(request.inquiryId())
                .orElseThrow(() -> AppException.notFound("Inquiry not found"));
        if (!inq.inquiry().buyerId().equals(buyerId)) {
            throw AppException.forbidden("Only the inquiry buyer may request a viewing appointment");
        }

        Instant now = Instant.now();
        UUID id = UUID.randomUUID();
        appointmentRepository.insert(new Appointment(
                id,
                request.inquiryId(),
                request.requestedStartAt(),
                request.requestedEndAt(),
                AppointmentStatus.REQUESTED,
                request.meetingLocation() == null || request.meetingLocation().isBlank()
                        ? inq.propertyTitle() + ", " + inq.propertyCity()
                        : request.meetingLocation().trim(),
                request.notes() == null ? null : request.notes().trim(),
                null,
                now,
                now
        ));

        inquiryRepository.updateInquiryStatus(inq.inquiry().id(), InquiryStatus.VIEWING_REQUESTED, now);
        auditService.record(buyerId, "APPOINTMENT_REQUESTED", "APPOINTMENT", id,
                Map.of("inquiryId", request.inquiryId().toString()));
        notificationService.notifySafely(
                inq.sellerOwnerUserId(),
                NotificationType.APPOINTMENT_UPDATE,
                "New viewing request",
                "Viewing requested for \"" + inq.propertyTitle() + "\" at " + request.requestedStartAt() + ".",
                Map.of("appointmentId", id.toString(), "inquiryId", request.inquiryId().toString())
        );
        return toView(appointmentRepository.findById(id).orElseThrow());
    }

    public PagedResponse<AppointmentView> listMine(UUID userId, AppointmentStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<AppointmentView> items = appointmentRepository.findForUser(userId, status, safePage, safeSize)
                .stream().map(this::toView).toList();
        long total = appointmentRepository.countForUser(userId, status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PagedResponse<AppointmentView> listAllForAdmin(AppointmentStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<AppointmentView> items = appointmentRepository.findAllForAdmin(status, safePage, safeSize)
                .stream().map(this::toView).toList();
        long total = appointmentRepository.countAllForAdmin(status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public AppointmentView getPermitted(UUID actorId, Set<AdminPermissionCode> permissions, UUID appointmentId) {
        AppointmentSummaryRow row = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> AppException.notFound("Appointment not found"));
        boolean isParticipant = row.buyerId().equals(actorId) || row.sellerOwnerUserId().equals(actorId);
        boolean isAdmin = permissions != null && permissions.contains(AdminPermissionCode.MANAGE_REPORTS);
        if (!isParticipant && !isAdmin) {
            throw AppException.forbidden("You do not have access to this appointment");
        }
        return toView(row);
    }

    @Transactional
    public AppointmentView respond(UUID sellerUserId, UUID appointmentId, RespondAppointmentRequest request) {
        AppointmentSummaryRow row = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> AppException.notFound("Appointment not found"));
        if (!row.sellerOwnerUserId().equals(sellerUserId)) {
            throw AppException.forbidden("Only the property seller may respond to this viewing request");
        }

        AppointmentStatus status = request.appointmentStatus();
        if (status != AppointmentStatus.ACCEPTED
                && status != AppointmentStatus.DECLINED
                && status != AppointmentStatus.RESCHEDULE_PROPOSED) {
            throw AppException.badRequest("Response status must be ACCEPTED, DECLINED, or RESCHEDULE_PROPOSED");
        }

        Appointment current = row.appointment();
        Instant startAt = current.requestedStartAt();
        Instant endAt = current.requestedEndAt();
        if (status == AppointmentStatus.RESCHEDULE_PROPOSED) {
            if (request.proposedStartAt() == null || request.proposedEndAt() == null
                    || !request.proposedEndAt().isAfter(request.proposedStartAt())) {
                throw AppException.badRequest("Proposed end time must be later than start time");
            }
            startAt = request.proposedStartAt();
            endAt = request.proposedEndAt();
        }

        String location = request.meetingLocation() != null && !request.meetingLocation().isBlank()
                ? request.meetingLocation().trim()
                : current.meetingLocation();

        Instant now = Instant.now();
        appointmentRepository.updateScheduleAndStatus(
                appointmentId, startAt, endAt, status, location,
                request.responseMessage() == null ? current.sellerResponse() : request.responseMessage().trim(),
                null, now);

        notificationService.notifySafely(
                row.buyerId(),
                NotificationType.APPOINTMENT_UPDATE,
                "Appointment " + status.name().replace('_', ' ').toLowerCase(),
                "Seller updated your viewing request for \"" + row.propertyTitle() + "\" to " + status.name() + ".",
                Map.of("appointmentId", appointmentId.toString(), "status", status.name())
        );
        return toView(appointmentRepository.findById(appointmentId).orElseThrow());
    }

    @Transactional
    public AppointmentView cancel(UUID actorId, UUID appointmentId) {
        AppointmentSummaryRow row = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> AppException.notFound("Appointment not found"));
        if (!row.buyerId().equals(actorId) && !row.sellerOwnerUserId().equals(actorId)) {
            throw AppException.forbidden("Only appointment participants may cancel it");
        }
        Appointment current = row.appointment();
        Instant now = Instant.now();
        appointmentRepository.updateScheduleAndStatus(
                appointmentId, current.requestedStartAt(), current.requestedEndAt(),
                AppointmentStatus.CANCELLED, current.meetingLocation(), current.sellerResponse(), actorId, now);

        UUID otherUser = row.buyerId().equals(actorId) ? row.sellerOwnerUserId() : row.buyerId();
        notificationService.notifySafely(
                otherUser,
                NotificationType.APPOINTMENT_UPDATE,
                "Viewing appointment cancelled",
                "The viewing appointment for \"" + row.propertyTitle() + "\" was cancelled.",
                Map.of("appointmentId", appointmentId.toString())
        );
        return toView(appointmentRepository.findById(appointmentId).orElseThrow());
    }

    @Transactional
    public AppointmentView complete(UUID actorId, UUID appointmentId) {
        AppointmentSummaryRow row = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> AppException.notFound("Appointment not found"));
        if (!row.buyerId().equals(actorId) && !row.sellerOwnerUserId().equals(actorId)) {
            throw AppException.forbidden("Only appointment participants may complete it");
        }
        Appointment current = row.appointment();
        appointmentRepository.updateScheduleAndStatus(
                appointmentId, current.requestedStartAt(), current.requestedEndAt(),
                AppointmentStatus.COMPLETED, current.meetingLocation(), current.sellerResponse(),
                current.cancelledByUserId(), Instant.now());
        return toView(appointmentRepository.findById(appointmentId).orElseThrow());
    }

    private AppointmentView toView(AppointmentSummaryRow row) {
        Appointment a = row.appointment();
        return new AppointmentView(
                a.id(),
                a.inquiryId(),
                row.propertyId(),
                row.propertyTitle(),
                row.propertyCity(),
                row.buyerId(),
                row.buyerName(),
                row.sellerOwnerUserId(),
                row.sellerName(),
                a.requestedStartAt(),
                a.requestedEndAt(),
                a.appointmentStatus(),
                a.meetingLocation(),
                a.sellerResponse(),
                a.cancelledByUserId(),
                a.createdAt(),
                a.updatedAt()
        );
    }
}
