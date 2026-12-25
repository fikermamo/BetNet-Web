package com.realestate.service.engagement;

import com.realestate.domain.entity.Conversation;
import com.realestate.domain.entity.Inquiry;
import com.realestate.domain.entity.Message;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.InquiryStatus;
import com.realestate.domain.enums.NotificationType;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.EngagementDtos.ConversationDetailView;
import com.realestate.presentation.dto.EngagementDtos.CreateInquiryRequest;
import com.realestate.presentation.dto.EngagementDtos.InquiryView;
import com.realestate.presentation.dto.EngagementDtos.MessageView;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.engagement.InquiryConversationRepository.InquirySummaryRow;
import com.realestate.repository.engagement.InquiryConversationRepository.MessageRow;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.service.administration.AuditService;
import com.realestate.service.agreement.AgreementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class InquiryService {

    private final InquiryConversationRepository repository;
    private final PropertyRepository propertyRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private AgreementService agreementService;

    @Autowired(required = false)
    public void setAgreementService(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    public InquiryService(InquiryConversationRepository repository,
                          PropertyRepository propertyRepository,
                          NotificationService notificationService,
                          AuditService auditService) {
        this.repository = repository;
        this.propertyRepository = propertyRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public InquiryView createInquiry(UUID buyerId, CreateInquiryRequest request) {
        PropertySummaryRow propRow = propertyRepository.findPublicSummaryById(request.propertyId())
                .orElseThrow(() -> AppException.notFound("Published property listing not found"));
        if (propRow.ownerUserId().equals(buyerId)) {
            throw AppException.badRequest("You cannot submit a buyer inquiry on your own property");
        }
        if (agreementService != null) {
            agreementService.requireCurrentAcceptance(
                    buyerId, "BUYER", "Please accept the BetNet Buyer Commission Agreement before contacting sellers.");
        }

        Instant now = Instant.now();
        Optional<InquirySummaryRow> existing = repository.findExistingByBuyerAndProperty(buyerId, request.propertyId());
        if (existing.isPresent()) {
            InquirySummaryRow row = existing.get();
            sendMessage(buyerId, row.conversationId(), request.message());
            return repository.findInquiryById(row.inquiry().id()).map(this::toInquiryView).orElseThrow();
        }

        UUID inquiryId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        String subject = (request.subject() == null || request.subject().isBlank())
                ? "Inquiry about " + propRow.property().title()
                : request.subject().trim();

        repository.insertInquiry(new Inquiry(
                inquiryId,
                buyerId,
                propRow.property().sellerId(),
                request.propertyId(),
                subject,
                InquiryStatus.NEW,
                now,
                now
        ));
        repository.insertConversation(new Conversation(conversationId, inquiryId, now));
        repository.insertMessage(new Message(
                UUID.randomUUID(),
                conversationId,
                buyerId,
                request.message().trim(),
                now,
                null
        ));

        auditService.record(buyerId, "INQUIRY_CREATED", "INQUIRY", inquiryId,
                Map.of("propertyId", request.propertyId().toString()));
        notificationService.notifySafely(
                propRow.ownerUserId(),
                NotificationType.NEW_INQUIRY,
                "New property inquiry",
                "You received an inquiry for \"" + propRow.property().title() + "\".",
                Map.of("inquiryId", inquiryId.toString(), "propertyId", request.propertyId().toString())
        );
        return repository.findInquiryById(inquiryId).map(this::toInquiryView).orElseThrow();
    }

    public PagedResponse<InquiryView> listMine(UUID userId, InquiryStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<InquiryView> items = repository.findForUser(userId, status, safePage, safeSize)
                .stream().map(this::toInquiryView).toList();
        long total = repository.countForUser(userId, status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PagedResponse<InquiryView> listAllForAdmin(InquiryStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<InquiryView> items = repository.findAllForAdmin(status, safePage, safeSize)
                .stream().map(this::toInquiryView).toList();
        long total = repository.countAllForAdmin(status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public InquiryView getPermittedInquiry(UUID actorId, Set<AdminPermissionCode> permissions, UUID inquiryId) {
        InquirySummaryRow row = repository.findInquiryById(inquiryId)
                .orElseThrow(() -> AppException.notFound("Inquiry not found"));
        boolean isParticipant = row.inquiry().buyerId().equals(actorId) || row.sellerOwnerUserId().equals(actorId);
        boolean isAdmin = permissions != null && permissions.contains(AdminPermissionCode.MANAGE_REPORTS);
        if (!isParticipant && !isAdmin) {
            throw AppException.forbidden("You are not a participant in this inquiry");
        }
        return toInquiryView(row);
    }

    @Transactional
    public InquiryView updateStatus(UUID actorId, UUID inquiryId, InquiryStatus status) {
        InquirySummaryRow row = repository.findInquiryById(inquiryId)
                .orElseThrow(() -> AppException.notFound("Inquiry not found"));
        boolean isParticipant = row.inquiry().buyerId().equals(actorId) || row.sellerOwnerUserId().equals(actorId);
        if (!isParticipant) {
            throw AppException.forbidden("Only inquiry participants can update inquiry status");
        }
        repository.updateInquiryStatus(inquiryId, status, Instant.now());
        return repository.findInquiryById(inquiryId).map(this::toInquiryView).orElseThrow();
    }

    public ConversationDetailView getConversationDetail(UUID userId, UUID conversationId) {
        InquirySummaryRow row = requireConversationParticipant(userId, conversationId);
        List<MessageView> messages = repository.findMessages(conversationId).stream()
                .map(this::toMessageView)
                .toList();
        return new ConversationDetailView(toInquiryView(row), messages);
    }

    @Transactional
    public MessageView sendMessage(UUID senderId, UUID conversationId, String content) {
        if (content == null || content.isBlank()) {
            throw AppException.badRequest("Message content is required", "content");
        }
        InquirySummaryRow row = requireConversationParticipant(senderId, conversationId);
        Instant now = Instant.now();
        UUID messageId = UUID.randomUUID();

        repository.insertMessage(new Message(
                messageId,
                conversationId,
                senderId,
                content.trim(),
                now,
                null
        ));

        if (row.sellerOwnerUserId().equals(senderId) && row.inquiry().inquiryStatus() == InquiryStatus.NEW) {
            repository.updateInquiryStatus(row.inquiry().id(), InquiryStatus.RESPONDED, now);
        }

        UUID recipientId = row.inquiry().buyerId().equals(senderId)
                ? row.sellerOwnerUserId()
                : row.inquiry().buyerId();
        notificationService.notifySafely(
                recipientId,
                NotificationType.NEW_MESSAGE,
                "New message on " + row.propertyTitle(),
                content.trim().length() > 140 ? content.trim().substring(0, 140) + "..." : content.trim(),
                Map.of("conversationId", conversationId.toString(), "inquiryId", row.inquiry().id().toString())
        );

        return repository.findMessages(conversationId).stream()
                .filter(m -> m.message().id().equals(messageId))
                .findFirst()
                .map(this::toMessageView)
                .orElseThrow();
    }

    @Transactional
    public void markMessageRead(UUID readerId, UUID conversationId, UUID messageId) {
        requireConversationParticipant(readerId, conversationId);
        repository.markMessageRead(conversationId, messageId, readerId, Instant.now());
    }

    private InquirySummaryRow requireConversationParticipant(UUID userId, UUID conversationId) {
        InquirySummaryRow row = repository.findByConversationId(conversationId)
                .orElseThrow(() -> AppException.notFound("Conversation not found"));
        boolean isParticipant = row.inquiry().buyerId().equals(userId) || row.sellerOwnerUserId().equals(userId);
        if (!isParticipant) {
            throw AppException.forbidden("You do not have access to this private conversation");
        }
        return row;
    }

    private InquiryView toInquiryView(InquirySummaryRow row) {
        Inquiry i = row.inquiry();
        return new InquiryView(
                i.id(),
                i.buyerId(),
                row.buyerName(),
                i.sellerId(),
                row.sellerOwnerUserId(),
                row.sellerName(),
                i.propertyId(),
                row.propertyTitle(),
                row.propertyCity(),
                row.conversationId(),
                i.subject(),
                i.inquiryStatus(),
                i.createdAt(),
                i.updatedAt()
        );
    }

    private MessageView toMessageView(MessageRow row) {
        Message m = row.message();
        return new MessageView(
                m.id(),
                m.conversationId(),
                m.senderId(),
                row.senderName(),
                m.messageContent(),
                m.sentAt(),
                m.readAt()
        );
    }
}
