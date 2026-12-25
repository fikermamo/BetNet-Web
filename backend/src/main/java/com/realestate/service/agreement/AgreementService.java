package com.realestate.service.agreement;

import com.realestate.domain.entity.AgreementAcceptance;
import com.realestate.domain.entity.CommissionAgreement;
import com.realestate.exception.AppException;
import com.realestate.repository.agreement.AgreementRepository;
import com.realestate.service.administration.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class AgreementService {

    private static final BigDecimal DEFAULT_RATE = new BigDecimal("0.02");
    private static final BigDecimal MAX_RATE = new BigDecimal("0.20");

    private final AgreementRepository repository;
    private final AuditService auditService;

    public AgreementService(AgreementRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    public CommissionAgreement getCurrentAgreement(String rawType) {
        String type = normalizeType(rawType);
        return repository.findCurrentPublishedByType(type)
                .orElseGet(() -> seedDefaultAgreement(type));
    }

    public List<CommissionAgreement> listVersions(String rawType) {
        String type = normalizeType(rawType);
        List<CommissionAgreement> versions = repository.findVersionsByType(type);
        if (versions.isEmpty()) {
            return List.of(seedDefaultAgreement(type));
        }
        return versions;
    }

    public boolean hasAcceptedCurrentVersion(UUID userId, String rawType) {
        if (userId == null) {
            return false;
        }
        CommissionAgreement current = getCurrentAgreement(rawType);
        return repository.findAcceptance(userId, current.agreementType(), current.version()).isPresent();
    }

    public Optional<AgreementAcceptance> getCurrentAcceptance(UUID userId, String rawType) {
        CommissionAgreement current = getCurrentAgreement(rawType);
        return repository.findAcceptance(userId, current.agreementType(), current.version());
    }

    public void requireCurrentAcceptance(UUID userId, String rawType, String message) {
        if (!hasAcceptedCurrentVersion(userId, rawType)) {
            throw AppException.badRequest(message, "agreement");
        }
    }

    @Transactional
    public AgreementAcceptance acceptCurrentAgreement(UUID userId,
                                                      String userRole,
                                                      String rawType,
                                                      UUID propertyId,
                                                      UUID transactionId) {
        CommissionAgreement current = getCurrentAgreement(rawType);
        Optional<AgreementAcceptance> existing = repository.findAcceptance(userId, current.agreementType(), current.version());
        if (existing.isPresent()) {
            return existing.get();
        }

        Instant now = Instant.now();
        AgreementAcceptance acceptance = new AgreementAcceptance(
                UUID.randomUUID(),
                userId,
                userRole,
                current.id(),
                current.agreementType(),
                current.version(),
                current.content(),
                current.commissionRate(),
                propertyId,
                transactionId,
                "ACCEPTED",
                now
        );
        repository.saveAcceptance(acceptance);
        auditService.record(userId, "AGREEMENT_ACCEPTED", "AGREEMENT", current.id(),
                Map.of("type", current.agreementType(), "version", current.version(),
                        "commissionRate", current.commissionRate().toPlainString()));
        return acceptance;
    }

    public List<AgreementAcceptance> listMyAcceptances(UUID userId) {
        return repository.findAcceptancesByUser(userId);
    }

    public List<AgreementAcceptance> listAcceptancesByType(String rawType) {
        return repository.findAcceptancesByType(normalizeType(rawType));
    }

    @Transactional
    public CommissionAgreement createDraftVersion(UUID adminId,
                                                    String rawType,
                                                    String version,
                                                    String title,
                                                    String summary,
                                                    String content,
                                                    BigDecimal commissionRate) {
        String type = normalizeType(rawType);
        if (version == null || version.isBlank()) {
            throw AppException.badRequest("Agreement version is required.", "version");
        }
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw AppException.badRequest("Agreement title and content are required.", "content");
        }
        BigDecimal rate = validateRate(commissionRate);
        Instant now = Instant.now();
        CommissionAgreement draft = new CommissionAgreement(
                UUID.randomUUID(),
                type,
                version.trim(),
                title.trim(),
                summary != null ? summary.trim() : "",
                content.trim(),
                rate,
                "DRAFT",
                now,
                adminId,
                now,
                null
        );
        repository.saveAgreement(draft);
        auditService.record(adminId, "AGREEMENT_DRAFT_CREATED", "AGREEMENT", draft.id(),
                Map.of("type", type, "version", draft.version()));
        return draft;
    }

    @Transactional
    public CommissionAgreement updateDraftVersion(UUID adminId,
                                                    UUID agreementId,
                                                    String title,
                                                    String summary,
                                                    String content,
                                                    BigDecimal commissionRate) {
        CommissionAgreement existing = repository.findAgreementById(agreementId)
                .orElseThrow(() -> AppException.notFound("Agreement version not found"));
        if (!"DRAFT".equalsIgnoreCase(existing.status())) {
            throw AppException.badRequest("Published or archived agreement versions are immutable and cannot be edited.");
        }
        BigDecimal rate = commissionRate != null ? validateRate(commissionRate) : existing.commissionRate();
        CommissionAgreement updated = new CommissionAgreement(
                existing.id(),
                existing.agreementType(),
                existing.version(),
                title != null && !title.isBlank() ? title.trim() : existing.title(),
                summary != null ? summary.trim() : existing.summary(),
                content != null && !content.isBlank() ? content.trim() : existing.content(),
                rate,
                "DRAFT",
                existing.effectiveDate(),
                existing.createdByAdminId(),
                existing.createdAt(),
                null
        );
        repository.saveAgreement(updated);
        auditService.record(adminId, "AGREEMENT_DRAFT_UPDATED", "AGREEMENT", updated.id(),
                Map.of("type", updated.agreementType(), "version", updated.version()));
        return updated;
    }

    @Transactional
    public CommissionAgreement publishVersion(UUID adminId, UUID agreementId, Instant effectiveDate) {
        CommissionAgreement target = repository.findAgreementById(agreementId)
                .orElseThrow(() -> AppException.notFound("Agreement version not found"));
        if ("PUBLISHED".equalsIgnoreCase(target.status())) {
            return target;
        }
        Instant now = Instant.now();
        for (CommissionAgreement old : repository.findVersionsByType(target.agreementType())) {
            if ("PUBLISHED".equalsIgnoreCase(old.status()) && !old.id().equals(target.id())) {
                repository.saveAgreement(new CommissionAgreement(
                        old.id(), old.agreementType(), old.version(), old.title(), old.summary(),
                        old.content(), old.commissionRate(), "ARCHIVED", old.effectiveDate(),
                        old.createdByAdminId(), old.createdAt(), old.publishedAt()
                ));
            }
        }
        CommissionAgreement published = new CommissionAgreement(
                target.id(),
                target.agreementType(),
                target.version(),
                target.title(),
                target.summary(),
                target.content(),
                target.commissionRate(),
                "PUBLISHED",
                effectiveDate != null ? effectiveDate : now,
                adminId,
                target.createdAt(),
                now
        );
        repository.saveAgreement(published);
        auditService.record(adminId, "AGREEMENT_PUBLISHED", "AGREEMENT", published.id(),
                Map.of("type", published.agreementType(), "version", published.version()));
        return published;
    }

    private BigDecimal validateRate(BigDecimal rate) {
        BigDecimal value = rate == null ? DEFAULT_RATE : rate;
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(MAX_RATE) > 0) {
            throw AppException.badRequest("Commission rate must be between 0.00 and 0.20.", "commissionRate");
        }
        return value.setScale(4, RoundingMode.HALF_UP);
    }

    private String normalizeType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            throw AppException.badRequest("Agreement type is required.", "agreementType");
        }
        String normalized = rawType.trim().toUpperCase(Locale.ROOT);
        if (!List.of("BUYER", "SELLER", "GENERAL", "PRIVACY").contains(normalized)) {
            throw AppException.badRequest("Unsupported agreement type: " + rawType, "agreementType");
        }
        return normalized;
    }

    private CommissionAgreement seedDefaultAgreement(String type) {
        Instant now = Instant.now();
        String title;
        String summary;
        String content;
        switch (type) {
            case "BUYER" -> {
                title = "BetNet Buyer Commission Agreement";
                summary = "2% buyer commission on the final agreed sale price when a sale is concluded under this agreement.";
                content = """
                        DRAFT FOR ETHIOPIAN LEGAL REVIEW — NOT LEGAL ADVICE.

                        1. Commission Obligation (2% Buyer Commission)
                        BetNet charges a 2% commission based on the final agreed sale price when a property sale is successfully concluded under this agreement. Example: on a final agreed price of 5,000,000 ETB, the buyer commission is 100,000 ETB. This commission is separate from the purchase price paid to the seller.

                        2. Buyer Responsibilities
                        - Provide accurate identity and contact information.
                        - Inspect the property and review its available documents and verification status.
                        - Follow the agreed transaction and payment procedures.
                        - Never submit false payment confirmations, forged receipts, or falsely confirm property handover.

                        3. Written Contract & Ethiopian Law Notice
                        Digital acceptance of this agreement does not replace written immovable-property sale contracts, notarization, or registration required under Ethiopian law (including Ethiopian Civil Code Articles 2877–2879, Commercial Code brokerage rules, and Criminal Code anti-forgery provisions).

                        4. Disputes, Cancellation & Limitations
                        Suspected forgery or false information may result in transaction hold, evidence preservation, and administrative review.
                        """;
            }
            case "SELLER" -> {
                title = "BetNet Seller Commission Agreement";
                summary = "2% seller commission on the final agreed sale price, separate from subscription fees.";
                content = """
                        DRAFT FOR ETHIOPIAN LEGAL REVIEW — NOT LEGAL ADVICE.

                        1. Commission Obligation (2% Seller Commission)
                        BetNet charges a 2% commission based on the final agreed sale price when a property sale is successfully concluded under this agreement. Example: on a final agreed price of 5,000,000 ETB, the seller commission is 100,000 ETB. This commission is separate from seller subscription fees.

                        2. Seller Responsibilities
                        - Provide accurate property details and hold legal ownership or valid authorization to sell.
                        - Upload authentic supporting documents and cooperate with inspection and verification.
                        - Never knowingly upload forged documents or make false ownership claims.
                        - Confirm receipt of purchase payment only when actually received, and cooperate with handover and legal transfer procedures.

                        3. Written Contract & Ethiopian Law Notice
                        Digital acceptance does not replace legally required written immovable-property contracts or official Land Administration registration (Ethiopian Civil Code Articles 2877–2879).
                        """;
            }
            case "PRIVACY" -> {
                title = "BetNet Privacy and Transaction Data Policy";
                summary = "How BetNet stores and protects identity records, property documents, and payment evidence.";
                content = """
                        DRAFT FOR LEGAL REVIEW.
                        Identity documents, title deeds, commission payment receipts, and transaction agreements are stored privately with role-based access controls and immutable audit logs.
                        """;
            }
            default -> {
                title = "BetNet General Transaction Conditions";
                summary = "General conditions governing property inquiries, price negotiation, handover, and disputes.";
                content = """
                        DRAFT FOR ETHIOPIAN LEGAL REVIEW.
                        BetNet facilitates verified discovery, price confirmation, separate commission tracking, and administrative completion review. All parties must comply with applicable Ethiopian law.
                        """;
            }
        }
        CommissionAgreement seeded = new CommissionAgreement(
                UUID.randomUUID(),
                type,
                "1.0",
                title,
                summary,
                content,
                DEFAULT_RATE,
                "PUBLISHED",
                now,
                null,
                now,
                now
        );
        repository.saveAgreement(seeded);
        return seeded;
    }
}
