package com.realestate.repository.engagement;

import com.realestate.domain.entity.Conversation;
import com.realestate.domain.entity.Inquiry;
import com.realestate.domain.entity.Message;
import com.realestate.domain.enums.InquiryStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InquiryConversationRepository {

    record InquirySummaryRow(
            Inquiry inquiry,
            UUID conversationId,
            String propertyTitle,
            String propertyCity,
            String buyerName,
            String sellerName,
            UUID sellerOwnerUserId
    ) {
    }

    record MessageRow(
            Message message,
            String senderName
    ) {
    }

    void insertInquiry(Inquiry inquiry);

    void insertConversation(Conversation conversation);

    void insertMessage(Message message);

    Optional<InquirySummaryRow> findInquiryById(UUID inquiryId);

    Optional<InquirySummaryRow> findByConversationId(UUID conversationId);

    Optional<InquirySummaryRow> findExistingByBuyerAndProperty(UUID buyerId, UUID propertyId);

    List<InquirySummaryRow> findForUser(UUID userId, InquiryStatus status, int page, int size);

    long countForUser(UUID userId, InquiryStatus status);

    List<InquirySummaryRow> findAllForAdmin(InquiryStatus status, int page, int size);

    long countAllForAdmin(InquiryStatus status);

    void updateInquiryStatus(UUID inquiryId, InquiryStatus status, Instant updatedAt);

    List<MessageRow> findMessages(UUID conversationId);

    void markMessageRead(UUID conversationId, UUID messageId, UUID readerId, Instant readAt);
}
