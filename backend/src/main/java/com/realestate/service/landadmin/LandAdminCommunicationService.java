package com.realestate.service.landadmin;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.LandAdminCommunication;
import com.realestate.domain.entity.LandAdminCommunication.AttachmentMeta;
import com.realestate.domain.entity.LandAdminOffice;
import com.realestate.domain.entity.PropertyDocument;
import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.CommunicationChannel;
import com.realestate.domain.enums.CommunicationDirection;
import com.realestate.domain.enums.CommunicationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.LandAdminDtos.AttachmentView;
import com.realestate.presentation.dto.LandAdminDtos.InboundEmailWebhookPayload;
import com.realestate.presentation.dto.LandAdminDtos.LandAdminCommunicationView;
import com.realestate.presentation.dto.LandAdminDtos.LandAdminOfficeRequest;
import com.realestate.presentation.dto.LandAdminDtos.LandAdminOfficeView;
import com.realestate.presentation.dto.LandAdminDtos.RecordManualCommunicationRequest;
import com.realestate.presentation.dto.LandAdminDtos.SendLandAdminEmailRequest;
import com.realestate.repository.landadmin.LandAdminCommunicationRepository;
import com.realestate.repository.landadmin.LandAdminOfficeRepository;
import com.realestate.repository.property.PropertyMediaRepository;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.landadmin.LandAdminEmailProvider.EmailSendResult;
import com.realestate.service.landadmin.LandAdminEmailProvider.OutboundEmailCommand;
import com.realestate.service.seller.FileStorageService;
import com.realestate.service.seller.FileStorageService.StoredFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LandAdminCommunicationService {

    private static final Pattern SUBJECT_VERIF_PATTERN =
            Pattern.compile("\\[BN-VERIF-([0-9a-fA-F\\-]{36})\\]");

    public record AuthorizedAttachmentDownload(AttachmentMeta meta, Resource resource) {
    }

    private final LandAdminOfficeRepository officeRepository;
    private final LandAdminCommunicationRepository communicationRepository;
    private final PropertyVerificationRepository verificationRepository;
    private final PropertyMediaRepository mediaRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;
    private final LandAdminEmailProvider emailProvider;
    private final AuditService auditService;
    private final AppProperties appProperties;
    private final String mailFrom;
    private final String mailFromName;

    public LandAdminCommunicationService(LandAdminOfficeRepository officeRepository,
                                         LandAdminCommunicationRepository communicationRepository,
                                         PropertyVerificationRepository verificationRepository,
                                         PropertyMediaRepository mediaRepository,
                                         UserRepository userRepository,
                                         FileStorageService fileStorageService,
                                         LandAdminEmailProvider emailProvider,
                                         AuditService auditService,
                                         AppProperties appProperties,
                                         @Value("${app.mail.from:}") String mailFrom,
                                         @Value("${app.mail.from-name:Bet Net}") String mailFromName) {
        this.officeRepository = officeRepository;
        this.communicationRepository = communicationRepository;
        this.verificationRepository = verificationRepository;
        this.mediaRepository = mediaRepository;
        this.userRepository = userRepository;
        this.fileStorageService = fileStorageService;
        this.emailProvider = emailProvider;
        this.auditService = auditService;
        this.appProperties = appProperties;
        this.mailFrom = mailFrom;
        this.mailFromName = mailFromName;
    }

    public List<LandAdminOfficeView> listOffices(String search, boolean activeOnly) {
        return officeRepository.findAll(search, activeOnly).stream()
                .map(this::toOfficeView)
                .toList();
    }

    @Transactional
    public LandAdminOfficeView createOffice(UUID adminId, LandAdminOfficeRequest req) {
        Instant now = Instant.now();
        UUID id = UUID.randomUUID();
        String email = normalizeBlank(req.officialEmail());
        boolean emailVerified = req.emailVerified() && email != null;
        LandAdminOffice office = new LandAdminOffice(
                id,
                req.officeName().trim(),
                req.region().trim(),
                req.city().trim(),
                normalizeBlank(req.subCity()),
                normalizeBlank(req.department()),
                email,
                emailVerified,
                req.acceptsEmail() && email != null,
                normalizeBlank(req.phone()),
                normalizeBlank(req.physicalAddress()),
                normalizeBlank(req.notes()),
                req.active(),
                emailVerified ? adminId : null,
                emailVerified ? now : null,
                now,
                now
        );
        officeRepository.insert(office);
        auditService.record(adminId, "LAND_ADMIN_OFFICE_CREATED", "LAND_ADMIN_OFFICE", id,
                Map.of("officeName", office.officeName(), "emailVerified", office.emailVerified()));
        return toOfficeView(office);
    }

    @Transactional
    public LandAdminOfficeView updateOffice(UUID adminId, UUID officeId, LandAdminOfficeRequest req) {
        LandAdminOffice existing = officeRepository.findById(officeId)
                .orElseThrow(() -> AppException.notFound("Land administration office not found"));
        Instant now = Instant.now();
        String email = normalizeBlank(req.officialEmail());
        boolean emailVerified = req.emailVerified() && email != null;
        LandAdminOffice updated = new LandAdminOffice(
                existing.id(),
                req.officeName().trim(),
                req.region().trim(),
                req.city().trim(),
                normalizeBlank(req.subCity()),
                normalizeBlank(req.department()),
                email,
                emailVerified,
                req.acceptsEmail() && email != null,
                normalizeBlank(req.phone()),
                normalizeBlank(req.physicalAddress()),
                normalizeBlank(req.notes()),
                req.active(),
                emailVerified ? (existing.verifiedBy() != null ? existing.verifiedBy() : adminId) : null,
                emailVerified ? (existing.verifiedAt() != null ? existing.verifiedAt() : now) : null,
                existing.createdAt(),
                now
        );
        officeRepository.update(updated);
        auditService.record(adminId, "LAND_ADMIN_OFFICE_UPDATED", "LAND_ADMIN_OFFICE", officeId,
                Map.of("officeName", updated.officeName(), "emailVerified", updated.emailVerified()));
        return toOfficeView(updated);
    }

    public List<LandAdminCommunicationView> listTimeline(UUID verificationId,
                                                         String search,
                                                         CommunicationChannel channel,
                                                         CommunicationStatus status) {
        verificationRepository.findById(verificationId)
                .orElseThrow(() -> AppException.notFound("Property verification record not found"));
        return communicationRepository.findByVerificationId(verificationId, search, channel, status)
                .stream()
                .map(this::toCommunicationView)
                .toList();
    }

    @Transactional
    public LandAdminCommunicationView sendOfficialEmail(UUID adminId,
                                                        UUID verificationId,
                                                        SendLandAdminEmailRequest req,
                                                        List<MultipartFile> uploadedFiles) {
        if (!req.adminConfirmed()) {
            throw AppException.badRequest(
                    "Administrator confirmation is required before sending an official verification request",
                    "adminConfirmed");
        }
        PropertyVerification verification = verificationRepository.findById(verificationId)
                .orElseThrow(() -> AppException.notFound("Property verification record not found"));
        LandAdminOffice office = officeRepository.findById(req.officeId())
                .orElseThrow(() -> AppException.notFound("Land administration office not found"));

        if (!office.active()) {
            throw AppException.badRequest("Selected land administration office is inactive", "officeId");
        }
        if (!office.acceptsEmail() || office.officialEmail() == null || office.officialEmail().isBlank()) {
            throw AppException.badRequest("Selected office does not accept email; record manual communication instead", "officeId");
        }
        if (!office.emailVerified()) {
            throw AppException.badRequest("Office official email must be verified before sending", "officeId");
        }

        List<AttachmentMeta> attachments = collectAttachments(verification.propertyId(), verificationId,
                req.propertyDocumentIds(), uploadedFiles);

        Instant now = Instant.now();
        UUID commId = UUID.randomUUID();
        String threadId = normalizeBlank(req.threadId()) != null ? req.threadId().trim() : UUID.randomUUID().toString();
        String messageIdHeader = "<" + commId + "@betnet.et>";
        String taggedSubject = tagSubject(req.subject().trim(), verificationId);

        EmailSendResult result = emailProvider.send(new OutboundEmailCommand(
                mailFrom,
                mailFromName,
                office.officialEmail(),
                taggedSubject,
                req.body().trim(),
                messageIdHeader,
                normalizeBlank(req.inReplyToMessageId()),
                attachments
        ));

        CommunicationStatus status = result.sent() ? CommunicationStatus.SENT : CommunicationStatus.FAILED;
        LandAdminCommunication record = new LandAdminCommunication(
                commId,
                verificationId,
                verification.propertyId(),
                office.id(),
                CommunicationChannel.EMAIL,
                CommunicationDirection.OUTBOUND,
                threadId,
                messageIdHeader,
                normalizeBlank(req.inReplyToMessageId()),
                taggedSubject,
                req.body().trim(),
                office.officialEmail(),
                normalizeBlank(mailFrom),
                status,
                result.failureReason(),
                null,
                office.department(),
                null,
                now,
                adminId,
                true,
                attachments,
                now,
                now
        );
        communicationRepository.insert(record);

        auditService.record(adminId,
                result.sent() ? "LAND_ADMIN_EMAIL_SENT" : "LAND_ADMIN_EMAIL_FAILED",
                "PROPERTY_VERIFICATION",
                verificationId,
                Map.of("communicationId", commId.toString(),
                        "officeId", office.id().toString(),
                        "recipientEmail", office.officialEmail(),
                        "status", status.name()));

        return toCommunicationView(record);
    }

    @Transactional
    public LandAdminCommunicationView recordManualCommunication(UUID adminId,
                                                                UUID verificationId,
                                                                RecordManualCommunicationRequest req,
                                                                List<MultipartFile> uploadedFiles) {
        if (req.channel() == CommunicationChannel.EMAIL && req.direction() == CommunicationDirection.OUTBOUND) {
            throw AppException.badRequest("Use the Send Email action for outbound official emails", "channel");
        }
        PropertyVerification verification = verificationRepository.findById(verificationId)
                .orElseThrow(() -> AppException.notFound("Property verification record not found"));
        if (req.officeId() != null && officeRepository.findById(req.officeId()).isEmpty()) {
            throw AppException.notFound("Land administration office not found");
        }

        List<AttachmentMeta> attachments = collectAttachments(verification.propertyId(), verificationId,
                req.propertyDocumentIds(), uploadedFiles);
        Instant now = Instant.now();
        UUID commId = UUID.randomUUID();
        LandAdminCommunication record = new LandAdminCommunication(
                commId,
                verificationId,
                verification.propertyId(),
                req.officeId(),
                req.channel(),
                req.direction(),
                UUID.randomUUID().toString(),
                null,
                null,
                req.subject().trim(),
                req.body().trim(),
                null,
                null,
                req.direction() == CommunicationDirection.INBOUND ? CommunicationStatus.RECEIVED : CommunicationStatus.LOGGED,
                null,
                normalizeBlank(req.officialName()),
                normalizeBlank(req.department()),
                normalizeBlank(req.referenceNumber()),
                req.contactedAt() != null ? req.contactedAt() : now,
                adminId,
                true,
                attachments,
                now,
                now
        );
        communicationRepository.insert(record);
        auditService.record(adminId, "LAND_ADMIN_MANUAL_LOGGED", "PROPERTY_VERIFICATION", verificationId,
                Map.of("communicationId", commId.toString(),
                        "channel", req.channel().name(),
                        "direction", req.direction().name()));
        return toCommunicationView(record);
    }

    @Transactional
    public LandAdminCommunicationView receiveInboundEmailWebhook(String providedSecret,
                                                                 InboundEmailWebhookPayload payload,
                                                                 List<MultipartFile> uploadedFiles) {
        String expected = appProperties.getLandAdmin().getInboundWebhookSecret();
        if (expected == null || expected.isBlank()) {
            throw AppException.forbidden("Inbound email webhook is not configured");
        }
        if (providedSecret == null || !MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSecret.getBytes(StandardCharsets.UTF_8))) {
            throw AppException.forbidden("Invalid inbound webhook secret");
        }

        Optional<LandAdminCommunication> parent = Optional.empty();
        if (payload.inReplyToHeader() != null && !payload.inReplyToHeader().isBlank()) {
            parent = communicationRepository.findByMessageIdHeader(payload.inReplyToHeader());
        }
        if (parent.isEmpty() && payload.threadId() != null && !payload.threadId().isBlank()) {
            parent = communicationRepository.findByThreadId(payload.threadId()).stream().findFirst();
        }

        UUID verificationId = payload.propertyVerificationId() != null
                ? payload.propertyVerificationId()
                : parent.map(LandAdminCommunication::propertyVerificationId)
                .orElseGet(() -> extractVerificationIdFromSubject(payload.subject()));
        if (verificationId == null) {
            throw AppException.badRequest("Could not match inbound email to a property verification request");
        }
        PropertyVerification verification = verificationRepository.findById(verificationId)
                .orElseThrow(() -> AppException.notFound("Matched property verification record not found"));

        List<AttachmentMeta> attachments = collectAttachments(verification.propertyId(), verificationId, null, uploadedFiles);
        Instant now = Instant.now();
        UUID commId = UUID.randomUUID();
        LandAdminCommunication record = new LandAdminCommunication(
                commId,
                verificationId,
                verification.propertyId(),
                parent.map(LandAdminCommunication::officeId).orElse(null),
                CommunicationChannel.EMAIL,
                CommunicationDirection.INBOUND,
                parent.map(LandAdminCommunication::threadId).orElse(normalizeBlank(payload.threadId()) != null
                        ? payload.threadId() : UUID.randomUUID().toString()),
                normalizeBlank(payload.messageIdHeader()),
                normalizeBlank(payload.inReplyToHeader()),
                payload.subject() == null || payload.subject().isBlank() ? "(No Subject)" : payload.subject().trim(),
                payload.body() == null ? "" : payload.body().trim(),
                normalizeBlank(payload.toEmail()),
                normalizeBlank(payload.fromEmail()),
                CommunicationStatus.RECEIVED,
                null,
                null,
                null,
                null,
                payload.receivedAt() != null ? payload.receivedAt() : now,
                null,
                false,
                attachments,
                now,
                now
        );
        communicationRepository.insert(record);
        auditService.record(null, "LAND_ADMIN_EMAIL_RECEIVED", "PROPERTY_VERIFICATION", verificationId,
                Map.of("communicationId", commId.toString(),
                        "fromEmail", String.valueOf(payload.fromEmail())));
        return toCommunicationView(record);
    }

    public AuthorizedAttachmentDownload downloadAttachment(UUID adminId, UUID communicationId, int index) {
        LandAdminCommunication comm = communicationRepository.findById(communicationId)
                .orElseThrow(() -> AppException.notFound("Communication record not found"));
        if (comm.attachments() == null || index < 0 || index >= comm.attachments().size()) {
            throw AppException.notFound("Attachment not found");
        }
        AttachmentMeta meta = comm.attachments().get(index);
        Resource resource = fileStorageService.loadAsResource(meta.storageKey());
        auditService.record(adminId, "LAND_ADMIN_ATTACHMENT_VIEWED", "LAND_ADMIN_COMMUNICATION", communicationId,
                Map.of("attachmentIndex", index, "filename", meta.originalFilename()));
        return new AuthorizedAttachmentDownload(meta, resource);
    }

    private List<AttachmentMeta> collectAttachments(UUID propertyId,
                                                    UUID verificationId,
                                                    List<UUID> propertyDocumentIds,
                                                    List<MultipartFile> uploadedFiles) {
        List<AttachmentMeta> list = new ArrayList<>();
        if (propertyDocumentIds != null) {
            for (UUID docId : propertyDocumentIds) {
                PropertyDocument doc = mediaRepository.findDocumentById(docId)
                        .orElseThrow(() -> AppException.notFound("Property document not found: " + docId));
                if (!doc.propertyId().equals(propertyId)) {
                    throw AppException.forbidden("Document does not belong to the property under verification");
                }
                list.add(new AttachmentMeta(
                        doc.privateFileKey(),
                        doc.originalFilename(),
                        doc.contentType(),
                        doc.fileSizeBytes(),
                        doc.id()
                ));
            }
        }
        if (uploadedFiles != null) {
            for (MultipartFile file : uploadedFiles) {
                if (file != null && !file.isEmpty()) {
                    StoredFile stored = fileStorageService.storeLandAdminAttachment(verificationId, file);
                    list.add(new AttachmentMeta(
                            stored.privateFileKey(),
                            stored.sanitizedFilename(),
                            stored.detectedContentType(),
                            stored.fileSizeBytes(),
                            null
                    ));
                }
            }
        }
        return list;
    }

    private String tagSubject(String subject, UUID verificationId) {
        String tag = "[BN-VERIF-" + verificationId + "]";
        return subject.contains(tag) ? subject : subject + " " + tag;
    }

    private UUID extractVerificationIdFromSubject(String subject) {
        if (subject == null) {
            return null;
        }
        Matcher m = SUBJECT_VERIF_PATTERN.matcher(subject);
        return m.find() ? UUID.fromString(m.group(1)) : null;
    }

    private String normalizeBlank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private LandAdminOfficeView toOfficeView(LandAdminOffice o) {
        return new LandAdminOfficeView(
                o.id(), o.officeName(), o.region(), o.city(), o.subCity(), o.department(),
                o.officialEmail(), o.emailVerified(), o.acceptsEmail(), o.phone(),
                o.physicalAddress(), o.notes(), o.active(), o.verifiedBy(), o.verifiedAt(), o.updatedAt()
        );
    }

    private LandAdminCommunicationView toCommunicationView(LandAdminCommunication c) {
        String officeName = c.officeId() == null ? null
                : officeRepository.findById(c.officeId()).map(LandAdminOffice::officeName).orElse(null);
        String adminName = c.adminId() == null ? "System / Inbound"
                : userRepository.findById(c.adminId()).map(User::fullName).orElse("Administrator");
        List<AttachmentView> atts = new ArrayList<>();
        if (c.attachments() != null) {
            for (int i = 0; i < c.attachments().size(); i++) {
                AttachmentMeta m = c.attachments().get(i);
                atts.add(new AttachmentView(i, m.originalFilename(), m.contentType(), m.fileSizeBytes(), m.sourcePropertyDocumentId()));
            }
        }
        return new LandAdminCommunicationView(
                c.id(), c.propertyVerificationId(), c.propertyId(), c.officeId(), officeName,
                c.channel(), c.direction(), c.threadId(), c.messageIdHeader(), c.inReplyToHeader(),
                c.subject(), c.body(), c.recipientEmail(), c.senderEmail(), c.status(),
                c.failureReason(), c.officialName(), c.department(), c.referenceNumber(),
                c.contactedAt(), c.adminId(), adminName, c.adminConfirmed(), atts, c.createdAt()
        );
    }
}
