package com.realestate.repository.inmemory;

import com.realestate.domain.entity.*;
import com.realestate.domain.enums.*;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationHistoryView;
import com.realestate.repository.agreement.AgreementRepository;
import com.realestate.repository.audit.AuditLogRepository;
import com.realestate.repository.engagement.AppointmentRepository;
import com.realestate.repository.engagement.ContactMessageRepository;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.engagement.NotificationRepository;
import com.realestate.repository.landadmin.LandAdminCommunicationRepository;
import com.realestate.repository.landadmin.LandAdminOfficeRepository;
import com.realestate.repository.moderation.ReportRepository;
import com.realestate.repository.payment.BankAccountConfigRepository;
import com.realestate.repository.payment.PaymentRepository;
import com.realestate.repository.property.FavoriteRepository;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyMediaRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.sale.SaleTransactionRepository;
import com.realestate.repository.seller.SellerDocumentRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.seller.SellerVerificationHistoryRepository;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import com.realestate.repository.subscription.SubscriptionRepository;
import com.realestate.repository.user.EmailVerificationTokenRepository;
import com.realestate.repository.user.PasswordResetTokenRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Local in-memory persistence provider activated when app.persistence.provider=inmemory,
 * allowing the backend and demo portfolio to run locally without Firebase credentials.
 */
@Configuration
@ConditionalOnProperty(name = "app.persistence.provider", havingValue = "inmemory")
public class InMemoryRepositoryConfig {

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Set<RoleName>> userRoles = new ConcurrentHashMap<>();
    private final Map<UUID, EmailVerificationToken> emailTokens = new ConcurrentHashMap<>();
    private final Map<UUID, PasswordResetToken> resetTokens = new ConcurrentHashMap<>();
    private final Map<UUID, SellerProfile> sellers = new ConcurrentHashMap<>();
    private final Map<UUID, SellerVerificationDocument> sellerDocs = new ConcurrentHashMap<>();
    private final List<SellerVerificationHistory> sellerHistory = Collections.synchronizedList(new ArrayList<>());
    private final Map<UUID, SubscriptionPlan> plans = new ConcurrentHashMap<>();
    private final Map<UUID, Subscription> subscriptions = new ConcurrentHashMap<>();
    private final Map<UUID, Payment> payments = new ConcurrentHashMap<>();
    private final List<PaymentEvent> paymentEvents = Collections.synchronizedList(new ArrayList<>());
    private final AtomicReference<BankAccountConfig> bankConfig = new AtomicReference<>();
    private final Map<UUID, Property> properties = new ConcurrentHashMap<>();
    private final Map<UUID, PropertyImage> images = new ConcurrentHashMap<>();
    private final Map<UUID, PropertyDocument> propDocs = new ConcurrentHashMap<>();
    private final Map<UUID, PropertyVerification> verifications = new ConcurrentHashMap<>();
    private final Map<UUID, PropertyInspection> inspections = new ConcurrentHashMap<>();
    private final Map<String, Favorite> favorites = new ConcurrentHashMap<>();
    private final Map<UUID, Inquiry> inquiries = new ConcurrentHashMap<>();
    private final Map<UUID, Conversation> conversations = new ConcurrentHashMap<>();
    private final Map<UUID, Message> messages = new ConcurrentHashMap<>();
    private final Map<UUID, Appointment> appointments = new ConcurrentHashMap<>();
    private final Map<UUID, Notification> notifications = new ConcurrentHashMap<>();
    private final Map<UUID, Report> reports = new ConcurrentHashMap<>();
    private final List<AuditLogEntry> auditLogs = Collections.synchronizedList(new ArrayList<>());
    private final Map<UUID, LandAdminOffice> offices = new ConcurrentHashMap<>();
    private final Map<UUID, LandAdminCommunication> comms = new ConcurrentHashMap<>();
    private final Map<UUID, PurchaseRequest> purchaseRequests = new ConcurrentHashMap<>();
    private final Map<UUID, SaleTransaction> saleTransactions = new ConcurrentHashMap<>();
    private final List<TransactionEvent> txEvents = Collections.synchronizedList(new ArrayList<>());
    private final AtomicReference<BigDecimal> commissionRate = new AtomicReference<>(new BigDecimal("0.02"));
    private final Map<UUID, CommissionPayment> commissionPayments = new ConcurrentHashMap<>();
    private final Map<UUID, TransactionDocument> txDocuments = new ConcurrentHashMap<>();
    private final Map<UUID, TransactionDispute> txDisputes = new ConcurrentHashMap<>();
    private final Map<UUID, CommissionAgreement> agreements = new ConcurrentHashMap<>();
    private final List<AgreementAcceptance> agreementAcceptances = Collections.synchronizedList(new ArrayList<>());
    private final Map<UUID, ContactMessage> contactMessages = new ConcurrentHashMap<>();

    private static <T> List<T> page(List<T> list, int page, int size) {
        int from = Math.min(Math.max(0, page) * Math.max(1, size), list.size());
        int to = Math.min(from + Math.max(1, size), list.size());
        return list.subList(from, to);
    }

    private PropertyRepository.PropertySummaryRow toSummaryRow(Property p) {
        SellerProfile sp = sellers.get(p.sellerId());
        User u = sp != null ? users.get(sp.userId()) : null;
        UUID primaryImg = images.values().stream()
                .filter(i -> i.propertyId().equals(p.id()))
                .sorted(Comparator.comparing(PropertyImage::primary).reversed().thenComparingInt(PropertyImage::displayOrder))
                .map(PropertyImage::id).findFirst().orElse(null);
        PropertyVerification latestVer = verifications.values().stream()
                .filter(v -> v.propertyId().equals(p.id()))
                .max(Comparator.comparing(PropertyVerification::createdAt)).orElse(null);
        return new PropertyRepository.PropertySummaryRow(
                p,
                sp != null ? sp.userId() : null,
                sp != null ? sp.displayName() : "Seller",
                u != null ? u.fullName() : "Seller",
                sp != null ? sp.sellerType() : SellerType.OWNER,
                sp != null ? sp.verificationStatus() : VerificationStatus.PENDING,
                u != null ? u.accountStatus() : AccountStatus.ACTIVE,
                primaryImg,
                latestVer != null ? latestVer.verificationStatus() : null,
                latestVer != null && latestVer.inspectionRequired()
        );
    }

    private boolean matchesCriteria(PropertyRepository.PropertySummaryRow row, PropertyRepository.SearchCriteria c, boolean publicOnly) {
        Property p = row.property();
        if (publicOnly && (p.listingStatus() != ListingStatus.PUBLISHED
                || row.sellerVerificationStatus() != VerificationStatus.APPROVED
                || row.ownerAccountStatus() != AccountStatus.ACTIVE)) {
            return false;
        }
        if (c == null) return true;
        if (c.propertyType() != null && p.propertyType() != c.propertyType()) return false;
        if (c.listingType() != null && p.listingType() != c.listingType()) return false;
        if (c.minPrice() != null && p.price().compareTo(c.minPrice()) < 0) return false;
        if (c.maxPrice() != null && p.price().compareTo(c.maxPrice()) > 0) return false;
        if (c.minBedrooms() != null && (p.bedrooms() == null || p.bedrooms() < c.minBedrooms())) return false;
        if (c.minBathrooms() != null && (p.bathrooms() == null || p.bathrooms() < c.minBathrooms())) return false;
        if (c.minArea() != null && p.areaSize().compareTo(c.minArea()) < 0) return false;
        if (c.sellerId() != null && !p.sellerId().equals(c.sellerId())) return false;
        return true;
    }

    @Bean
    public UserRepository userRepository() {
        return new UserRepository() {
            public void insert(User user) { users.put(user.id(), user); }
            public Optional<User> findById(UUID id) { return Optional.ofNullable(users.get(id)); }
            public Optional<User> findByEmail(String e) {
                return users.values().stream().filter(u -> e != null && e.equalsIgnoreCase(u.email())).findFirst();
            }
            public Optional<User> findByPhone(String p) {
                return users.values().stream().filter(u -> p != null && p.equals(u.phone())).findFirst();
            }
            public Optional<User> findByLoginIdentifier(String id) {
                return id == null ? Optional.empty() : findByEmail(id.trim()).or(() -> findByPhone(id.trim()));
            }
            public boolean existsByEmail(String e) { return findByEmail(e).isPresent(); }
            public boolean existsByPhone(String p) { return findByPhone(p).isPresent(); }
            public void deletePendingVerificationUser(UUID userId) { users.remove(userId); userRoles.remove(userId); }
            public int updateProfile(UUID id, String fullName, String email, String phone, Instant updatedAt) {
                User u = users.get(id); if (u == null) return 0;
                users.put(id, new User(u.id(), fullName, email, phone, u.passwordHash(), u.accountStatus(), u.emailVerifiedAt(), u.phoneVerifiedAt(), u.createdAt(), updatedAt));
                return 1;
            }
            public int updatePasswordHash(UUID id, String hash, Instant updatedAt) {
                User u = users.get(id); if (u == null) return 0;
                users.put(id, new User(u.id(), u.fullName(), u.email(), u.phone(), hash, u.accountStatus(), u.emailVerifiedAt(), u.phoneVerifiedAt(), u.createdAt(), updatedAt));
                return 1;
            }
            public int markEmailVerified(UUID id, Instant verifiedAt) {
                User u = users.get(id); if (u == null) return 0;
                users.put(id, new User(u.id(), u.fullName(), u.email(), u.phone(), u.passwordHash(), AccountStatus.ACTIVE, verifiedAt, u.phoneVerifiedAt(), u.createdAt(), verifiedAt));
                return 1;
            }
            public int updateAccountStatus(UUID id, AccountStatus status, Instant updatedAt) {
                User u = users.get(id); if (u == null) return 0;
                users.put(id, new User(u.id(), u.fullName(), u.email(), u.phone(), u.passwordHash(), status, u.emailVerifiedAt(), u.phoneVerifiedAt(), u.createdAt(), updatedAt));
                return 1;
            }
            private List<User> filtered(String search, RoleName role, AccountStatus status) {
                String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
                return users.values().stream()
                        .filter(u -> q.isEmpty() || u.fullName().toLowerCase(Locale.ROOT).contains(q) || (u.email() != null && u.email().contains(q)))
                        .filter(u -> role == null || userRoles.getOrDefault(u.id(), Set.of()).contains(role))
                        .filter(u -> status == null || u.accountStatus() == status)
                        .sorted(Comparator.comparing(User::createdAt).reversed()).toList();
            }
            public List<User> findUsers(String s, RoleName r, AccountStatus st, int p, int sz) { return page(filtered(s, r, st), p, sz); }
            public long countUsers(String s, RoleName r, AccountStatus st) { return filtered(s, r, st).size(); }
        };
    }

    @Bean
    public RoleRepository roleRepository() {
        return new RoleRepository() {
            public Set<RoleName> findRolesByUserId(UUID userId) { return userRoles.getOrDefault(userId, Set.of()); }
            public Set<AdminPermissionCode> findPermissionsByUserId(UUID userId) {
                return findRolesByUserId(userId).contains(RoleName.ADMIN) ? EnumSet.allOf(AdminPermissionCode.class) : Set.of();
            }
            public void assignRole(UUID userId, RoleName roleName, Instant assignedAt) {
                userRoles.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(roleName);
            }
            public int removeRole(UUID userId, RoleName roleName) {
                return userRoles.getOrDefault(userId, Set.of()).remove(roleName) ? 1 : 0;
            }
        };
    }

    @Bean
    public EmailVerificationTokenRepository emailVerificationTokenRepository() {
        return new EmailVerificationTokenRepository() {
            public void insert(EmailVerificationToken t) { emailTokens.put(t.id(), t); }
            public Optional<EmailVerificationToken> findValidByTokenHash(String h, Instant now) {
                return emailTokens.values().stream().filter(t -> t.tokenHash().equals(h) && t.usedAt() == null && t.expiresAt().isAfter(now)).findFirst();
            }
            public int markUsed(UUID id, Instant usedAt) {
                EmailVerificationToken t = emailTokens.get(id); if (t == null) return 0;
                emailTokens.put(id, new EmailVerificationToken(t.id(), t.userId(), t.tokenHash(), t.expiresAt(), usedAt, t.createdAt(), t.attemptCount(), t.maxAttempts()));
                return 1;
            }
            public int invalidateUnusedForUser(UUID uid, Instant usedAt) {
                emailTokens.values().stream().filter(t -> t.userId().equals(uid) && t.usedAt() == null).forEach(t -> markUsed(t.id(), usedAt));
                return 1;
            }
        };
    }

    @Bean
    public PasswordResetTokenRepository passwordResetTokenRepository() {
        return new PasswordResetTokenRepository() {
            public void insert(PasswordResetToken t) { resetTokens.put(t.id(), t); }
            public Optional<PasswordResetToken> findValidByTokenHash(String h, Instant now) {
                return resetTokens.values().stream().filter(t -> t.tokenHash().equals(h) && t.usedAt() == null && t.expiresAt().isAfter(now)).findFirst();
            }
            public int markUsed(UUID id, Instant usedAt) {
                PasswordResetToken t = resetTokens.get(id); if (t == null) return 0;
                resetTokens.put(id, new PasswordResetToken(t.id(), t.userId(), t.tokenHash(), t.expiresAt(), usedAt, t.createdAt()));
                return 1;
            }
            public int invalidateUnusedForUser(UUID uid, Instant usedAt) {
                resetTokens.values().stream().filter(t -> t.userId().equals(uid) && t.usedAt() == null).forEach(t -> markUsed(t.id(), usedAt));
                return 1;
            }
        };
    }

    @Bean
    public SellerProfileRepository sellerProfileRepository() {
        return new SellerProfileRepository() {
            public void insert(SellerProfile sp) { sellers.put(sp.id(), sp); }
            public Optional<SellerProfile> findById(UUID id) { return Optional.ofNullable(sellers.get(id)); }
            public Optional<SellerAdminRow> findAdminRowById(UUID id) {
                SellerProfile sp = sellers.get(id); if (sp == null) return Optional.empty();
                User u = users.get(sp.userId());
                return Optional.of(new SellerAdminRow(sp, u != null ? u.fullName() : "", u != null ? u.email() : "", u != null ? u.phone() : "",
                        u != null ? u.accountStatus() : AccountStatus.ACTIVE));
            }
            public Optional<SellerProfile> findByUserId(UUID uid) {
                return sellers.values().stream().filter(s -> s.userId().equals(uid)).findFirst();
            }
            public int updateDetails(SellerProfile sp) { sellers.put(sp.id(), sp); return 1; }
            public int updateVerificationDecision(UUID id, VerificationStatus st, String notes, UUID revId, Instant at) {
                SellerProfile sp = sellers.get(id); if (sp == null) return 0;
                sellers.put(id, new SellerProfile(sp.id(), sp.userId(), sp.sellerType(), sp.displayName(), sp.bio(),
                        sp.businessRegistrationNumber(), sp.licenseNumber(), st, notes, revId, at, sp.createdAt(), at));
                return 1;
            }
            private List<SellerAdminRow> filtered(String s, VerificationStatus st, SellerType type) {
                String q = s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
                return sellers.values().stream()
                        .filter(sp -> st == null || sp.verificationStatus() == st)
                        .filter(sp -> type == null || sp.sellerType() == type)
                        .filter(sp -> q.isEmpty() || sp.displayName().toLowerCase(Locale.ROOT).contains(q))
                        .map(sp -> findAdminRowById(sp.id()).orElseThrow()).toList();
            }
            public List<SellerAdminRow> findSellers(String s, VerificationStatus st, SellerType t, int p, int sz) { return page(filtered(s, st, t), p, sz); }
            public long countSellers(String s, VerificationStatus st, SellerType t) { return filtered(s, st, t).size(); }
        };
    }

    @Bean
    public SellerDocumentRepository sellerDocumentRepository() {
        return new SellerDocumentRepository() {
            public void insert(SellerVerificationDocument d) { sellerDocs.put(d.id(), d); }
            public Optional<SellerVerificationDocument> findById(UUID id) { return Optional.ofNullable(sellerDocs.get(id)); }
            public List<SellerVerificationDocument> findBySellerId(UUID sid) {
                return sellerDocs.values().stream().filter(d -> d.sellerId().equals(sid)).toList();
            }
            public long countBySellerId(UUID sid) { return findBySellerId(sid).size(); }
            public int updateReviewDecision(UUID id, VerificationStatus st, UUID rev, String reason, Instant at) {
                SellerVerificationDocument d = sellerDocs.get(id); if (d == null) return 0;
                sellerDocs.put(id, new SellerVerificationDocument(d.id(), d.sellerId(), d.documentType(), d.originalFilename(),
                        d.contentType(), d.fileSizeBytes(), d.privateFileKey(), st, rev, reason, d.submittedAt(), at, d.createdAt()));
                return 1;
            }
            public int deleteByIdAndSellerId(UUID id, UUID sid) {
                SellerVerificationDocument d = sellerDocs.get(id);
                if (d != null && d.sellerId().equals(sid)) { sellerDocs.remove(id); return 1; }
                return 0;
            }
        };
    }

    @Bean
    public SellerVerificationHistoryRepository sellerVerificationHistoryRepository() {
        return new SellerVerificationHistoryRepository() {
            public void insert(SellerVerificationHistory e) { sellerHistory.add(e); }
            public List<SellerVerificationHistoryView> findBySellerId(UUID sid) {
                return sellerHistory.stream().filter(h -> h.sellerId().equals(sid))
                        .map(h -> new SellerVerificationHistoryView(h.id(), h.sellerId(), h.previousStatus(), h.newStatus(),
                                h.actorId(), users.containsKey(h.actorId()) ? users.get(h.actorId()).fullName() : "System", h.notes(), h.createdAt()))
                        .toList();
            }
        };
    }

    @Bean
    public SubscriptionPlanRepository subscriptionPlanRepository() {
        return new SubscriptionPlanRepository() {
            public List<SubscriptionPlan> findAllActive() { return plans.values().stream().filter(SubscriptionPlan::active).sorted(Comparator.comparing(SubscriptionPlan::price)).toList(); }
            public List<SubscriptionPlan> findAll() { return plans.values().stream().sorted(Comparator.comparing(SubscriptionPlan::price)).toList(); }
            public Optional<SubscriptionPlan> findById(UUID id) { return Optional.ofNullable(plans.get(id)); }
            public Optional<SubscriptionPlan> findDefaultFreePlan() { return plans.values().stream().filter(p -> p.price().compareTo(BigDecimal.ZERO) == 0).findFirst(); }
            public void insert(SubscriptionPlan p) { plans.put(p.id(), p); }
            public void update(SubscriptionPlan p) { plans.put(p.id(), p); }
        };
    }

    @Bean
    public SubscriptionRepository subscriptionRepository() {
        return new SubscriptionRepository() {
            private SubscriptionDetailRow toDetail(Subscription s) {
                SubscriptionPlan p = plans.get(s.planId());
                SellerProfile sp = sellers.get(s.sellerId());
                User u = sp != null ? users.get(sp.userId()) : null;
                return new SubscriptionDetailRow(s, p != null ? p.name() : "Plan", p != null ? p.price() : BigDecimal.ZERO,
                        p != null ? p.currency() : "ETB", p != null ? p.billingInterval() : BillingInterval.MONTHLY,
                        p != null ? p.maxActiveListings() : 10, sp != null ? sp.displayName() : "Seller",
                        u != null ? u.fullName() : "Seller", sp != null ? sp.userId() : null);
            }
            public void insert(Subscription s) { subscriptions.put(s.id(), s); }
            public void updateState(UUID id, SubscriptionStatus st, Instant start, Instant end, Instant grace, boolean autoRenew, Instant upd) {
                Subscription s = subscriptions.get(id); if (s == null) return;
                subscriptions.put(id, new Subscription(s.id(), s.sellerId(), s.planId(), st, start, end, grace, autoRenew, s.createdAt(), upd));
            }
            public Optional<SubscriptionDetailRow> findById(UUID id) { return Optional.ofNullable(subscriptions.get(id)).map(this::toDetail); }
            public Optional<SubscriptionDetailRow> findCurrentEffectiveBySellerId(UUID sid) {
                return subscriptions.values().stream().filter(s -> s.sellerId().equals(sid) && (s.subscriptionStatus() == SubscriptionStatus.ACTIVE || s.subscriptionStatus() == SubscriptionStatus.GRACE_PERIOD))
                        .max(Comparator.comparing(Subscription::createdAt)).map(this::toDetail);
            }
            public List<SubscriptionDetailRow> findHistoryBySellerId(UUID sid, int p, int sz) {
                return page(subscriptions.values().stream().filter(s -> s.sellerId().equals(sid)).map(this::toDetail).toList(), p, sz);
            }
            public long countBySellerId(UUID sid) { return subscriptions.values().stream().filter(s -> s.sellerId().equals(sid)).count(); }
            public List<SubscriptionDetailRow> findAllForAdmin(SubscriptionStatus st, int p, int sz) {
                return page(subscriptions.values().stream().filter(s -> st == null || s.subscriptionStatus() == st).map(this::toDetail).toList(), p, sz);
            }
            public long countAllForAdmin(SubscriptionStatus st) { return subscriptions.values().stream().filter(s -> st == null || s.subscriptionStatus() == st).count(); }
            public List<SubscriptionDetailRow> findActivePastEndDate(Instant now) { return List.of(); }
            public List<SubscriptionDetailRow> findGracePastEnd(Instant now) { return List.of(); }
            public void closeActiveAndGraceExcept(UUID sid, UUID keepId, SubscriptionStatus target, Instant now) {
                subscriptions.values().stream().filter(s -> s.sellerId().equals(sid) && !s.id().equals(keepId)
                        && (s.subscriptionStatus() == SubscriptionStatus.ACTIVE || s.subscriptionStatus() == SubscriptionStatus.GRACE_PERIOD))
                        .forEach(s -> updateState(s.id(), target, s.startDate(), s.endDate(), s.gracePeriodEnd(), s.autoRenew(), now));
            }
        };
    }

    @Bean
    public BankAccountConfigRepository bankAccountConfigRepository() {
        return new BankAccountConfigRepository() {
            public Optional<BankAccountConfig> findLatest() { return Optional.ofNullable(bankConfig.get()); }
            public Optional<BankAccountConfig> findActive() { return Optional.ofNullable(bankConfig.get()).filter(BankAccountConfig::active); }
            public void upsert(BankAccountConfig cfg) { bankConfig.set(cfg); }
        };
    }

    @Bean
    public PaymentRepository paymentRepository() {
        return new PaymentRepository() {
            private PaymentSummaryRow toRow(Payment p) {
                SellerProfile sp = sellers.get(p.sellerId());
                User u = sp != null ? users.get(sp.userId()) : null;
                User ver = p.verifiedBy() != null ? users.get(p.verifiedBy()) : null;
                return new PaymentSummaryRow(p, sp != null ? sp.displayName() : "Seller",
                        u != null ? u.fullName() : "Seller", sp != null ? sp.userId() : null,
                        ver != null ? ver.fullName() : null);
            }
            public void insert(Payment p) { payments.put(p.id(), p); }
            public Optional<PaymentSummaryRow> findById(UUID id) { return Optional.ofNullable(payments.get(id)).map(this::toRow); }
            public Optional<PaymentSummaryRow> findByTransactionReference(String ref) {
                return payments.values().stream().filter(p -> ref.equals(p.transactionReference())).findFirst().map(this::toRow);
            }
            public boolean existsByBankTransactionId(String id) {
                return payments.values().stream().anyMatch(p -> id != null && id.equalsIgnoreCase(p.bankTransactionId()));
            }
            public boolean existsActivePendingForSubscription(UUID sid) {
                return payments.values().stream().anyMatch(p -> p.subscriptionId().equals(sid) && p.paymentStatus() == PaymentStatus.PENDING_VERIFICATION);
            }
            public int submitManualDetailsAtomically(UUID id, String payer, BigDecimal amt, Instant dt, String bankTx, String key, String fileName, String contentType, long sz, Instant now) {
                Payment p = payments.get(id); if (p == null) return 0;
                payments.put(id, new Payment(p.id(), p.sellerId(), p.subscriptionId(), p.amount(), p.currency(), p.paymentProvider(),
                        p.transactionReference(), p.providerTransactionId(), PaymentStatus.PENDING_VERIFICATION, payer, amt, dt, bankTx,
                        key, fileName, contentType, sz, now, null, null, null, null, p.createdAt(), now));
                return 1;
            }
            public int markVerifiedAtomically(UUID id, UUID adminId, Instant now) {
                Payment p = payments.get(id); if (p == null) return 0;
                payments.put(id, new Payment(p.id(), p.sellerId(), p.subscriptionId(), p.amount(), p.currency(), p.paymentProvider(),
                        p.transactionReference(), p.providerTransactionId(), PaymentStatus.SUCCESS, p.payerName(), p.submittedAmount(),
                        p.paymentDate(), p.bankTransactionId(), p.receiptStorageKey(), p.receiptFileName(), p.receiptContentType(), p.receiptSizeBytes(),
                        p.submittedAt(), adminId, now, null, now, p.createdAt(), now));
                return 1;
            }
            public int markRejectedAtomically(UUID id, UUID adminId, String reason, Instant now) {
                Payment p = payments.get(id); if (p == null) return 0;
                payments.put(id, new Payment(p.id(), p.sellerId(), p.subscriptionId(), p.amount(), p.currency(), p.paymentProvider(),
                        p.transactionReference(), p.providerTransactionId(), PaymentStatus.REJECTED, p.payerName(), p.submittedAmount(),
                        p.paymentDate(), p.bankTransactionId(), p.receiptStorageKey(), p.receiptFileName(), p.receiptContentType(), p.receiptSizeBytes(),
                        p.submittedAt(), adminId, now, reason, null, p.createdAt(), now));
                return 1;
            }
            public void markStatus(UUID id, PaymentStatus st, String provId, Instant paidAt) {
                Payment p = payments.get(id); if (p == null) return;
                payments.put(id, new Payment(p.id(), p.sellerId(), p.subscriptionId(), p.amount(), p.currency(), p.paymentProvider(),
                        p.transactionReference(), provId, st, p.payerName(), p.submittedAmount(), p.paymentDate(), p.bankTransactionId(),
                        p.receiptStorageKey(), p.receiptFileName(), p.receiptContentType(), p.receiptSizeBytes(), p.submittedAt(),
                        p.verifiedBy(), p.verifiedAt(), p.rejectionReason(), paidAt, p.createdAt(), Instant.now()));
            }
            public boolean existsEventByProviderEventId(String eid) { return paymentEvents.stream().anyMatch(e -> eid.equals(e.providerEventId())); }
            public void insertEvent(PaymentEvent e) { paymentEvents.add(e); }
            public List<PaymentEvent> findEventsByPaymentId(UUID pid) { return paymentEvents.stream().filter(e -> e.paymentId().equals(pid)).toList(); }
            public List<PaymentSummaryRow> findBySellerId(UUID sid, int p, int sz) { return page(payments.values().stream().filter(x -> x.sellerId().equals(sid)).map(this::toRow).toList(), p, sz); }
            public long countBySellerId(UUID sid) { return payments.values().stream().filter(x -> x.sellerId().equals(sid)).count(); }
            public List<PaymentSummaryRow> findAllForAdmin(PaymentStatus st, int p, int sz) { return page(payments.values().stream().filter(x -> st == null || x.paymentStatus() == st).map(this::toRow).toList(), p, sz); }
            public long countAllForAdmin(PaymentStatus st) { return payments.values().stream().filter(x -> st == null || x.paymentStatus() == st).count(); }
            public BigDecimal sumConfirmedRevenue() {
                return payments.values().stream().filter(p -> p.paymentStatus() == PaymentStatus.SUCCESS).map(Payment::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
            }
        };
    }

    @Bean
    public PropertyRepository propertyRepository() {
        return new PropertyRepository() {
            public void insert(Property p) { properties.put(p.id(), p); }
            public int update(Property p) { properties.put(p.id(), p); return 1; }
            public int updateListingStatus(UUID id, ListingStatus st, Instant upd) {
                Property p = properties.get(id); if (p == null) return 0;
                properties.put(id, new Property(p.id(), p.sellerId(), p.title(), p.description(), p.propertyType(), p.listingType(),
                        p.price(), p.currency(), p.bedrooms(), p.bathrooms(), p.areaSize(), p.areaUnit(), p.landSize(), p.buildingSize(),
                        p.country(), p.region(), p.city(), p.subCity(), p.neighborhood(), p.addressDetails(), p.latitude(), p.longitude(),
                        p.videoUrl(), st, p.createdAt(), upd));
                return 1;
            }
            public int deleteById(UUID id) { properties.remove(id); return 1; }
            public Optional<Property> findById(UUID id) { return Optional.ofNullable(properties.get(id)); }
            public Optional<PropertySummaryRow> findSummaryById(UUID id) { return Optional.ofNullable(properties.get(id)).map(InMemoryRepositoryConfig.this::toSummaryRow); }
            public Optional<PropertySummaryRow> findPublicSummaryById(UUID id) {
                return findSummaryById(id).filter(r -> matchesCriteria(r, null, true));
            }
            public List<PropertySummaryRow> findPublicListings(SearchCriteria c, int p, int sz) {
                return page(findPublicStructuredMatches(c), p, sz);
            }
            public List<PropertySummaryRow> findPublicStructuredMatches(SearchCriteria c) {
                return properties.values().stream().map(InMemoryRepositoryConfig.this::toSummaryRow)
                        .filter(r -> matchesCriteria(r, c, true))
                        .sorted(Comparator.comparing((PropertySummaryRow r) -> r.property().createdAt()).reversed()).toList();
            }
            public long countPublicListings(SearchCriteria c) { return findPublicStructuredMatches(c).size(); }
            public List<PropertySummaryRow> findSellerListings(UUID sid, ListingStatus st, int p, int sz) {
                return page(properties.values().stream().filter(x -> x.sellerId().equals(sid) && (st == null || x.listingStatus() == st))
                        .map(InMemoryRepositoryConfig.this::toSummaryRow).sorted(Comparator.comparing((PropertySummaryRow r) -> r.property().createdAt()).reversed()).toList(), p, sz);
            }
            public long countSellerListings(UUID sid, ListingStatus st) {
                return properties.values().stream().filter(x -> x.sellerId().equals(sid) && (st == null || x.listingStatus() == st)).count();
            }
            public List<PropertySummaryRow> findAdminListings(String s, PropertyType pt, ListingStatus st, int p, int sz) {
                String q = s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
                return page(properties.values().stream().filter(x -> (pt == null || x.propertyType() == pt) && (st == null || x.listingStatus() == st)
                        && (q.isEmpty() || x.title().toLowerCase(Locale.ROOT).contains(q)))
                        .map(InMemoryRepositoryConfig.this::toSummaryRow).toList(), p, sz);
            }
            public long countAdminListings(String s, PropertyType pt, ListingStatus st) { return findAdminListings(s, pt, st, 0, Integer.MAX_VALUE).size(); }
            public List<PropertySummaryRow> findSimilarPublicProperties(UUID excl, PropertyType pt, String city, int limit) {
                return properties.values().stream().filter(x -> !x.id().equals(excl)).map(InMemoryRepositoryConfig.this::toSummaryRow)
                        .filter(r -> matchesCriteria(r, null, true)).limit(limit).toList();
            }
            public int countPublishedBySeller(UUID sid) { return (int) countSellerListings(sid, ListingStatus.PUBLISHED); }
            public int hideExcessPublishedListings(UUID sid, int keep, Instant now) { return 0; }
        };
    }

    @Bean
    public PropertyMediaRepository propertyMediaRepository() {
        return new PropertyMediaRepository() {
            public void insertImage(PropertyImage i) { images.put(i.id(), i); }
            public Optional<PropertyImage> findImageById(UUID id) { return Optional.ofNullable(images.get(id)); }
            public List<PropertyImage> findImagesByPropertyId(UUID pid) {
                return images.values().stream().filter(i -> i.propertyId().equals(pid)).sorted(Comparator.comparingInt(PropertyImage::displayOrder)).toList();
            }
            public int countImagesByPropertyId(UUID pid) { return findImagesByPropertyId(pid).size(); }
            public void clearPrimaryImage(UUID pid) {
                findImagesByPropertyId(pid).forEach(i -> images.put(i.id(), new PropertyImage(i.id(), i.propertyId(), i.originalFilename(), i.contentType(), i.fileSizeBytes(), i.storageKey(), i.displayOrder(), false, i.createdAt())));
            }
            public int updateImageOrderAndPrimary(UUID id, int order, boolean primary) {
                PropertyImage i = images.get(id); if (i == null) return 0;
                images.put(id, new PropertyImage(i.id(), i.propertyId(), i.originalFilename(), i.contentType(), i.fileSizeBytes(), i.storageKey(), order, primary, i.createdAt()));
                return 1;
            }
            public int deleteImage(UUID id) { return images.remove(id) != null ? 1 : 0; }
            public void insertDocument(PropertyDocument d) { propDocs.put(d.id(), d); }
            public Optional<PropertyDocument> findDocumentById(UUID id) { return Optional.ofNullable(propDocs.get(id)); }
            public List<PropertyDocument> findDocumentsByPropertyId(UUID pid) { return propDocs.values().stream().filter(d -> d.propertyId().equals(pid)).toList(); }
            public long countDocumentsByPropertyId(UUID pid) { return findDocumentsByPropertyId(pid).size(); }
        };
    }

    @Bean
    public PropertyVerificationRepository propertyVerificationRepository() {
        return new PropertyVerificationRepository() {
            public void insert(PropertyVerification v) { verifications.put(v.id(), v); }
            public Optional<PropertyVerification> findById(UUID id) { return Optional.ofNullable(verifications.get(id)); }
            public Optional<PropertyVerification> findLatestByPropertyId(UUID pid) {
                return verifications.values().stream().filter(v -> v.propertyId().equals(pid)).max(Comparator.comparing(PropertyVerification::createdAt));
            }
            public List<PropertyVerification> findHistoryByPropertyId(UUID pid) {
                return verifications.values().stream().filter(v -> v.propertyId().equals(pid)).toList();
            }
            public int updateDecision(UUID id, VerificationStatus st, UUID rev, String notes, boolean inspReq, Instant appAt, Instant upd) {
                PropertyVerification v = verifications.get(id); if (v == null) return 0;
                verifications.put(id, new PropertyVerification(v.id(), v.propertyId(), st, rev, notes, inspReq, appAt, v.createdAt(), upd));
                return 1;
            }
            public List<VerificationQueueRow> findQueue(String s, VerificationStatus st, int p, int sz) {
                return page(verifications.values().stream().filter(v -> st == null || v.verificationStatus() == st)
                        .map(v -> {
                            Property prop = properties.get(v.propertyId());
                            SellerProfile sp = prop != null ? sellers.get(prop.sellerId()) : null;
                            return new VerificationQueueRow(v, prop != null ? prop.title() : "", prop != null ? prop.propertyType() : PropertyType.HOUSE,
                                    prop != null ? prop.listingType() : ListingType.FOR_SALE, prop != null ? prop.price() : BigDecimal.ZERO,
                                    prop != null ? prop.currency() : "ETB", prop != null ? prop.city() : "", sp != null ? sp.displayName() : "");
                        }).toList(), p, sz);
            }
            public long countQueue(String s, VerificationStatus st) { return verifications.values().stream().filter(v -> st == null || v.verificationStatus() == st).count(); }
        };
    }

    @Bean
    public PropertyInspectionRepository propertyInspectionRepository() {
        return new PropertyInspectionRepository() {
            public void insert(PropertyInspection i) { inspections.put(i.id(), i); }
            public Optional<InspectionSummaryRow> findSummaryById(UUID id) { return Optional.empty(); }
            public List<InspectionSummaryRow> findByPropertyId(UUID pid) { return List.of(); }
            public List<InspectionSummaryRow> findByInspectorId(UUID iid, InspectionResult r, int p, int sz) { return List.of(); }
            public long countByInspectorId(UUID iid, InspectionResult r) { return 0; }
            public List<InspectionSummaryRow> findAllForAdmin(InspectionResult r, int p, int sz) { return List.of(); }
            public long countAllForAdmin(InspectionResult r) { return 0; }
            public int updateSchedule(UUID id, Instant at, Instant upd) { return 0; }
            public int submitReport(UUID id, Instant dt, InspectionResult r, String f, String e, Instant upd) { return 0; }
            public boolean hasPassedInspection(UUID pid) { return false; }
            public boolean isInspectorAssignedToProperty(UUID iid, UUID pid) { return false; }
        };
    }

    @Bean
    public FavoriteRepository favoriteRepository() {
        return new FavoriteRepository() {
            public void insertIfAbsent(Favorite f) { favorites.putIfAbsent(f.buyerId() + "_" + f.propertyId(), f); }
            public int delete(UUID b, UUID p) { return favorites.remove(b + "_" + p) != null ? 1 : 0; }
            public boolean exists(UUID b, UUID p) { return favorites.containsKey(b + "_" + p); }
            public List<Favorite> findByBuyerId(UUID b, int p, int sz) { return page(favorites.values().stream().filter(f -> f.buyerId().equals(b)).toList(), p, sz); }
            public long countByBuyerId(UUID b) { return favorites.values().stream().filter(f -> f.buyerId().equals(b)).count(); }
            public Set<UUID> findFavoritePropertyIds(UUID b) {
                Set<UUID> ids = new HashSet<>();
                favorites.values().stream().filter(f -> f.buyerId().equals(b)).forEach(f -> ids.add(f.propertyId()));
                return ids;
            }
        };
    }

    @Bean
    public InquiryConversationRepository inquiryConversationRepository() {
        return new InquiryConversationRepository() {
            public void insertInquiry(Inquiry i) { inquiries.put(i.id(), i); }
            public void insertConversation(Conversation c) { conversations.put(c.id(), c); }
            public void insertMessage(Message m) { messages.put(m.id(), m); }
            public Optional<InquirySummaryRow> findInquiryById(UUID id) { return Optional.empty(); }
            public Optional<InquirySummaryRow> findByConversationId(UUID cid) { return Optional.empty(); }
            public Optional<InquirySummaryRow> findExistingByBuyerAndProperty(UUID b, UUID p) { return Optional.empty(); }
            public List<InquirySummaryRow> findForUser(UUID uid, InquiryStatus st, int p, int sz) { return List.of(); }
            public long countForUser(UUID uid, InquiryStatus st) { return 0; }
            public List<InquirySummaryRow> findAllForAdmin(InquiryStatus st, int p, int sz) { return List.of(); }
            public long countAllForAdmin(InquiryStatus st) { return 0; }
            public void updateInquiryStatus(UUID id, InquiryStatus st, Instant upd) {}
            public List<MessageRow> findMessages(UUID cid) { return List.of(); }
            public void markMessageRead(UUID cid, UUID mid, UUID rid, Instant at) {}
        };
    }

    @Bean
    public AppointmentRepository appointmentRepository() {
        return new AppointmentRepository() {
            public void insert(Appointment a) { appointments.put(a.id(), a); }
            public Optional<AppointmentSummaryRow> findById(UUID id) { return Optional.empty(); }
            public List<AppointmentSummaryRow> findForUser(UUID u, AppointmentStatus s, int p, int sz) { return List.of(); }
            public long countForUser(UUID u, AppointmentStatus s) { return 0; }
            public List<AppointmentSummaryRow> findAllForAdmin(AppointmentStatus s, int p, int sz) { return List.of(); }
            public long countAllForAdmin(AppointmentStatus s) { return 0; }
            public void updateScheduleAndStatus(UUID id, Instant st, Instant end, AppointmentStatus s, String loc, String resp, UUID c, Instant upd) {}
        };
    }

    @Bean
    public NotificationRepository notificationRepository() {
        return new NotificationRepository() {
            public void insert(Notification n) { notifications.put(n.id(), n); }
            public List<Notification> findForUser(UUID u, boolean unread, int p, int sz) {
                return page(notifications.values().stream().filter(n -> n.userId().equals(u) && (!unread || n.readAt() == null)).toList(), p, sz);
            }
            public long countForUser(UUID u, boolean unread) { return findForUser(u, unread, 0, Integer.MAX_VALUE).size(); }
            public int markRead(UUID id, UUID u, Instant at) { return 0; }
            public int markAllRead(UUID u, Instant at) { return 0; }
            public List<AdminNotificationRow> findAllForAdmin(NotificationType t, int p, int sz) { return List.of(); }
            public long countAllForAdmin(NotificationType t) { return 0; }
        };
    }

    @Bean
    public ReportRepository reportRepository() {
        return new ReportRepository() {
            public void insert(Report r) { reports.put(r.id(), r); }
            public Optional<ReportSummaryRow> findById(UUID id) { return Optional.empty(); }
            public List<ReportSummaryRow> findAllForAdmin(ReportStatus st, int p, int sz) { return List.of(); }
            public long countAllForAdmin(ReportStatus st) { return 0; }
            public void updateResolution(UUID id, ReportStatus st, String res, UUID rev, Instant upd) {}
        };
    }

    @Bean
    public AuditLogRepository auditLogRepository() {
        return new AuditLogRepository() {
            public void insert(AuditLogEntry e) { auditLogs.add(e); }
            public List<AuditLogEntry> findRecent(int p, int sz) { return page(new ArrayList<>(auditLogs), p, sz); }
            public long countAll() { return auditLogs.size(); }
        };
    }

    @Bean
    public LandAdminOfficeRepository landAdminOfficeRepository() {
        return new LandAdminOfficeRepository() {
            public void insert(LandAdminOffice o) { offices.put(o.id(), o); }
            public void update(LandAdminOffice o) { offices.put(o.id(), o); }
            public Optional<LandAdminOffice> findById(UUID id) { return Optional.ofNullable(offices.get(id)); }
            public List<LandAdminOffice> findAll(String s, boolean active) { return new ArrayList<>(offices.values()); }
        };
    }

    @Bean
    public LandAdminCommunicationRepository landAdminCommunicationRepository() {
        return new LandAdminCommunicationRepository() {
            public void insert(LandAdminCommunication c) { comms.put(c.id(), c); }
            public Optional<LandAdminCommunication> findById(UUID id) { return Optional.ofNullable(comms.get(id)); }
            public Optional<LandAdminCommunication> findByMessageIdHeader(String h) { return Optional.empty(); }
            public List<LandAdminCommunication> findByVerificationId(UUID vid, String s, CommunicationChannel ch, CommunicationStatus st) {
                return comms.values().stream().filter(c -> c.propertyVerificationId().equals(vid)).toList();
            }
            public List<LandAdminCommunication> findByThreadId(String tid) {
                return comms.values().stream().filter(c -> tid.equals(c.threadId())).toList();
            }
        };
    }

    @Bean
    public SaleTransactionRepository saleTransactionRepository() {
        return new SaleTransactionRepository() {
            public void savePurchaseRequest(PurchaseRequest r) { purchaseRequests.put(r.id(), r); }
            public Optional<PurchaseRequest> findPurchaseRequestById(UUID id) { return Optional.ofNullable(purchaseRequests.get(id)); }
            public List<PurchaseRequest> findPurchaseRequestsByBuyer(UUID bid) {
                return purchaseRequests.values().stream().filter(r -> r.buyerId().equals(bid)).sorted(Comparator.comparing(PurchaseRequest::createdAt).reversed()).toList();
            }
            public List<PurchaseRequest> findPurchaseRequestsBySeller(UUID sid) {
                return purchaseRequests.values().stream().filter(r -> r.sellerId().equals(sid)).sorted(Comparator.comparing(PurchaseRequest::createdAt).reversed()).toList();
            }
            public void saveTransaction(SaleTransaction tx) { saleTransactions.put(tx.id(), tx); }
            public Optional<SaleTransaction> findTransactionById(UUID id) { return Optional.ofNullable(saleTransactions.get(id)); }
            public Optional<SaleTransaction> findTransactionByPurchaseRequestId(UUID pid) {
                return saleTransactions.values().stream().filter(t -> t.purchaseRequestId().equals(pid)).findFirst();
            }
            public List<SaleTransaction> findTransactionsByBuyer(UUID bid) {
                return saleTransactions.values().stream().filter(t -> t.buyerId().equals(bid)).sorted(Comparator.comparing(SaleTransaction::createdAt).reversed()).toList();
            }
            public List<SaleTransaction> findTransactionsBySeller(UUID sid) {
                return saleTransactions.values().stream().filter(t -> t.sellerId().equals(sid)).sorted(Comparator.comparing(SaleTransaction::createdAt).reversed()).toList();
            }
            public List<SaleTransaction> findAllTransactions() {
                return saleTransactions.values().stream().sorted(Comparator.comparing(SaleTransaction::createdAt).reversed()).toList();
            }
            public void saveEvent(TransactionEvent e) { txEvents.add(e); }
            public List<TransactionEvent> findEventsByTransactionId(UUID tid) {
                return txEvents.stream().filter(e -> e.transactionId().equals(tid)).sorted(Comparator.comparing(TransactionEvent::createdAt).reversed()).toList();
            }
            public BigDecimal getCommissionRate() { return commissionRate.get(); }
            public void setCommissionRate(BigDecimal r) { commissionRate.set(r); }
            public void saveCommissionPayment(CommissionPayment p) { commissionPayments.put(p.id(), p); }
            public Optional<CommissionPayment> findCommissionPaymentById(UUID id) { return Optional.ofNullable(commissionPayments.get(id)); }
            public List<CommissionPayment> findCommissionPaymentsByTransaction(UUID tid) {
                return commissionPayments.values().stream().filter(p -> p.transactionId().equals(tid))
                        .sorted(Comparator.comparing(CommissionPayment::submittedAt).reversed()).toList();
            }
            public List<CommissionPayment> findAllCommissionPayments() {
                return commissionPayments.values().stream().sorted(Comparator.comparing(CommissionPayment::submittedAt).reversed()).toList();
            }
            public void saveTransactionDocument(TransactionDocument doc) { txDocuments.put(doc.id(), doc); }
            public Optional<TransactionDocument> findTransactionDocumentById(UUID id) { return Optional.ofNullable(txDocuments.get(id)); }
            public List<TransactionDocument> findTransactionDocuments(UUID tid) {
                return txDocuments.values().stream().filter(d -> d.transactionId().equals(tid))
                        .sorted(Comparator.comparing(TransactionDocument::uploadedAt).reversed()).toList();
            }
            public void saveDispute(TransactionDispute disp) { txDisputes.put(disp.id(), disp); }
            public List<TransactionDispute> findDisputesByTransaction(UUID tid) {
                return txDisputes.values().stream().filter(d -> d.transactionId().equals(tid))
                        .sorted(Comparator.comparing(TransactionDispute::createdAt).reversed()).toList();
            }
            public List<TransactionDispute> findAllDisputes() {
                return txDisputes.values().stream().sorted(Comparator.comparing(TransactionDispute::createdAt).reversed()).toList();
            }
        };
    }

    @Bean
    public AgreementRepository agreementRepository() {
        return new AgreementRepository() {
            public void saveAgreement(CommissionAgreement a) { agreements.put(a.id(), a); }
            public Optional<CommissionAgreement> findAgreementById(UUID id) { return Optional.ofNullable(agreements.get(id)); }
            public Optional<CommissionAgreement> findCurrentPublishedByType(String type) {
                return findVersionsByType(type).stream()
                        .filter(a -> "PUBLISHED".equalsIgnoreCase(a.status()))
                        .max(Comparator.comparing(a -> a.publishedAt() != null ? a.publishedAt() : a.createdAt()));
            }
            public List<CommissionAgreement> findVersionsByType(String type) {
                return agreements.values().stream()
                        .filter(a -> type.equalsIgnoreCase(a.agreementType()))
                        .sorted(Comparator.comparing(CommissionAgreement::createdAt).reversed())
                        .toList();
            }
            public void saveAcceptance(AgreementAcceptance acc) { agreementAcceptances.add(acc); }
            public Optional<AgreementAcceptance> findAcceptance(UUID uid, String type, String ver) {
                return agreementAcceptances.stream()
                        .filter(a -> a.userId().equals(uid) && type.equalsIgnoreCase(a.agreementType())
                                && ver.equals(a.agreementVersion()) && "ACCEPTED".equalsIgnoreCase(a.status()))
                        .findFirst();
            }
            public List<AgreementAcceptance> findAcceptancesByUser(UUID uid) {
                return agreementAcceptances.stream().filter(a -> a.userId().equals(uid))
                        .sorted(Comparator.comparing(AgreementAcceptance::acceptedAt).reversed()).toList();
            }
            public List<AgreementAcceptance> findAcceptancesByType(String type) {
                return agreementAcceptances.stream().filter(a -> type.equalsIgnoreCase(a.agreementType()))
                        .sorted(Comparator.comparing(AgreementAcceptance::acceptedAt).reversed()).toList();
            }
        };
    }

    @Bean
    public ContactMessageRepository contactMessageRepository() {
        return new ContactMessageRepository() {
            public void insert(ContactMessage message) {
                contactMessages.put(message.id(), message);
            }
            public Optional<ContactMessage> findById(UUID id) {
                return Optional.ofNullable(contactMessages.get(id));
            }
            public List<ContactMessage> findAll(String status, int page, int size) {
                return page(contactMessages.values().stream()
                        .filter(m -> status == null || status.isBlank() || status.equalsIgnoreCase(m.status()))
                        .sorted(Comparator.comparing(ContactMessage::createdAt).reversed())
                        .toList(), page, size);
            }
            public long countAll(String status) {
                return contactMessages.values().stream()
                        .filter(m -> status == null || status.isBlank() || status.equalsIgnoreCase(m.status()))
                        .count();
            }
            public void updateStatus(UUID id, String status, String adminNote, UUID reviewedBy, Instant updatedAt) {
                contactMessages.computeIfPresent(id, (k, m) -> new ContactMessage(
                        m.id(), m.userId(), m.name(), m.email(), m.subject(), m.message(),
                        status, adminNote, reviewedBy, m.createdAt(), updatedAt));
            }
        };
    }
}
