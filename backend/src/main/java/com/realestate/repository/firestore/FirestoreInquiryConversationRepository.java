package com.realestate.repository.firestore;

import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.realestate.domain.entity.Conversation;
import com.realestate.domain.entity.Inquiry;
import com.realestate.domain.entity.Message;
import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.InquiryStatus;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
public class FirestoreInquiryConversationRepository implements InquiryConversationRepository {

    private static final String INQUIRIES = "inquiries";
    private static final String CONVERSATIONS = "conversations";
    private static final String MESSAGES = "messages";
    private static final Set<InquiryStatus> TERMINAL_STATUSES =
            EnumSet.of(InquiryStatus.CLOSED, InquiryStatus.CANCELLED, InquiryStatus.UNSUCCESSFUL);

    private final Firestore firestore;
    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;

    public FirestoreInquiryConversationRepository(Firestore firestore,
                                                  PropertyRepository propertyRepository,
                                                  UserRepository userRepository,
                                                  SellerProfileRepository sellerProfileRepository) {
        this.firestore = firestore;
        this.propertyRepository = propertyRepository;
        this.userRepository = userRepository;
        this.sellerProfileRepository = sellerProfileRepository;
    }

    @Override
    public void insertInquiry(Inquiry inquiry) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", inquiry.id().toString());
        data.put("buyerId", inquiry.buyerId().toString());
        data.put("sellerId", inquiry.sellerId().toString());
        data.put("propertyId", inquiry.propertyId().toString());
        data.put("subject", inquiry.subject());
        data.put("inquiryStatus", inquiry.inquiryStatus().name());
        data.put("createdAt", FirestoreSupport.toTimestamp(inquiry.createdAt()));
        data.put("updatedAt", FirestoreSupport.toTimestamp(inquiry.updatedAt()));
        FirestoreSupport.await(firestore.collection(INQUIRIES).document(inquiry.id().toString()).set(data));
    }

    @Override
    public void insertConversation(Conversation conversation) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", conversation.id().toString());
        data.put("inquiryId", conversation.inquiryId().toString());
        data.put("createdAt", FirestoreSupport.toTimestamp(conversation.createdAt()));
        FirestoreSupport.await(firestore.collection(CONVERSATIONS).document(conversation.id().toString()).set(data));
    }

    @Override
    public void insertMessage(Message message) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", message.id().toString());
        data.put("conversationId", message.conversationId().toString());
        data.put("senderId", message.senderId().toString());
        data.put("messageContent", message.messageContent());
        data.put("sentAt", FirestoreSupport.toTimestamp(message.sentAt()));
        data.put("readAt", FirestoreSupport.toTimestamp(message.readAt()));
        FirestoreSupport.await(firestore.collection(MESSAGES).document(message.id().toString()).set(data));
    }

    @Override
    public Optional<InquirySummaryRow> findInquiryById(UUID inquiryId) {
        DocumentSnapshot doc = FirestoreSupport.await(
                firestore.collection(INQUIRIES).document(inquiryId.toString()).get());
        return doc.exists() ? Optional.of(toSummary(mapInquiry(doc))) : Optional.empty();
    }

    @Override
    public Optional<InquirySummaryRow> findByConversationId(UUID conversationId) {
        DocumentSnapshot conv = FirestoreSupport.await(
                firestore.collection(CONVERSATIONS).document(conversationId.toString()).get());
        if (!conv.exists()) {
            return Optional.empty();
        }
        UUID inquiryId = FirestoreSupport.getUuid(conv, "inquiryId");
        return inquiryId == null ? Optional.empty() : findInquiryById(inquiryId);
    }

    @Override
    public Optional<InquirySummaryRow> findExistingByBuyerAndProperty(UUID buyerId, UUID propertyId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(INQUIRIES)
                                .whereEqualTo("buyerId", buyerId.toString())
                                .whereEqualTo("propertyId", propertyId.toString()))
                .stream()
                .map(this::mapInquiry)
                .filter(i -> !TERMINAL_STATUSES.contains(i.inquiryStatus()))
                .sorted(Comparator.comparing(Inquiry::createdAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .findFirst()
                .map(this::toSummary);
    }

    @Override
    public List<InquirySummaryRow> findForUser(UUID userId, InquiryStatus status, int page, int size) {
        return FirestoreSupport.paginate(filterForUser(userId, status), page, size);
    }

    @Override
    public long countForUser(UUID userId, InquiryStatus status) {
        return filterForUser(userId, status).size();
    }

    @Override
    public List<InquirySummaryRow> findAllForAdmin(InquiryStatus status, int page, int size) {
        Query query = firestore.collection(INQUIRIES);
        if (status != null) {
            query = query.whereEqualTo("inquiryStatus", status.name());
        }
        List<InquirySummaryRow> all = FirestoreSupport.fetchAll(query).stream()
                .map(this::mapInquiry)
                .sorted(inquiryOrder())
                .map(this::toSummary)
                .toList();
        return FirestoreSupport.paginate(all, page, size);
    }

    @Override
    public long countAllForAdmin(InquiryStatus status) {
        Query query = firestore.collection(INQUIRIES);
        if (status != null) {
            query = query.whereEqualTo("inquiryStatus", status.name());
        }
        return FirestoreSupport.await(query.count().get()).getCount();
    }

    @Override
    public void updateInquiryStatus(UUID inquiryId, InquiryStatus status, Instant updatedAt) {
        FirestoreSupport.await(firestore.collection(INQUIRIES).document(inquiryId.toString()).update(
                "inquiryStatus", status.name(),
                "updatedAt", FirestoreSupport.toTimestamp(updatedAt)
        ));
    }

    @Override
    public List<MessageRow> findMessages(UUID conversationId) {
        return FirestoreSupport.fetchAll(
                        firestore.collection(MESSAGES).whereEqualTo("conversationId", conversationId.toString()))
                .stream()
                .map(this::mapMessage)
                .sorted(Comparator.comparing(Message::sentAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(m -> new MessageRow(
                        m,
                        userRepository.findById(m.senderId()).map(User::fullName).orElse("User")
                ))
                .toList();
    }

    @Override
    public void markMessageRead(UUID conversationId, UUID messageId, UUID readerId, Instant readAt) {
        DocumentReference ref = firestore.collection(MESSAGES).document(messageId.toString());
        FirestoreSupport.runTransaction(firestore, tx -> {
            DocumentSnapshot doc = FirestoreSupport.await(tx.get(ref));
            if (!doc.exists()) {
                return null;
            }
            if (!conversationId.toString().equals(doc.getString("conversationId"))) {
                return null;
            }
            if (readerId.toString().equals(doc.getString("senderId"))) {
                return null;
            }
            if (doc.getTimestamp("readAt") == null) {
                tx.update(ref, "readAt", FirestoreSupport.toTimestamp(readAt));
            }
            return null;
        });
    }

    private List<InquirySummaryRow> filterForUser(UUID userId, InquiryStatus status) {
        Optional<SellerProfile> seller = sellerProfileRepository.findByUserId(userId);
        Query query = firestore.collection(INQUIRIES);
        if (status != null) {
            query = query.whereEqualTo("inquiryStatus", status.name());
        }
        return FirestoreSupport.fetchAll(query).stream()
                .map(this::mapInquiry)
                .filter(i -> i.buyerId().equals(userId)
                        || (seller.isPresent() && i.sellerId().equals(seller.get().id())))
                .sorted(inquiryOrder())
                .map(this::toSummary)
                .toList();
    }

    private Comparator<Inquiry> inquiryOrder() {
        return Comparator.comparing(Inquiry::updatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Inquiry::createdAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private InquirySummaryRow toSummary(Inquiry inquiry) {
        UUID conversationId = FirestoreSupport.fetchAll(
                        firestore.collection(CONVERSATIONS)
                                .whereEqualTo("inquiryId", inquiry.id().toString())
                                .limit(1))
                .stream()
                .findFirst()
                .map(d -> FirestoreSupport.getUuid(d, "id"))
                .orElse(null);

        Optional<Property> property = propertyRepository.findById(inquiry.propertyId());
        String buyerName = userRepository.findById(inquiry.buyerId()).map(User::fullName).orElse("Buyer");
        Optional<SellerProfile> seller = sellerProfileRepository.findById(inquiry.sellerId());
        UUID sellerOwnerId = seller.map(SellerProfile::userId).orElse(null);
        String sellerName = seller.map(SellerProfile::displayName)
                .filter(s -> s != null && !s.isBlank())
                .orElseGet(() -> sellerOwnerId == null ? "Seller"
                        : userRepository.findById(sellerOwnerId).map(User::fullName).orElse("Seller"));

        return new InquirySummaryRow(
                inquiry,
                conversationId,
                property.map(Property::title).orElse("Property"),
                property.map(Property::city).orElse(""),
                buyerName,
                sellerName,
                sellerOwnerId
        );
    }

    private Inquiry mapInquiry(DocumentSnapshot doc) {
        return new Inquiry(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "buyerId"),
                FirestoreSupport.getUuid(doc, "sellerId"),
                FirestoreSupport.getUuid(doc, "propertyId"),
                doc.getString("subject"),
                InquiryStatus.valueOf(doc.getString("inquiryStatus")),
                FirestoreSupport.getInstant(doc, "createdAt"),
                FirestoreSupport.getInstant(doc, "updatedAt")
        );
    }

    private Message mapMessage(QueryDocumentSnapshot doc) {
        return new Message(
                FirestoreSupport.getUuid(doc, "id"),
                FirestoreSupport.getUuid(doc, "conversationId"),
                FirestoreSupport.getUuid(doc, "senderId"),
                doc.getString("messageContent"),
                FirestoreSupport.getInstant(doc, "sentAt"),
                FirestoreSupport.getInstant(doc, "readAt")
        );
    }
}
