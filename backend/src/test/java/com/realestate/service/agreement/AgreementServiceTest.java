package com.realestate.service.agreement;

import com.realestate.domain.entity.AgreementAcceptance;
import com.realestate.domain.entity.CommissionAgreement;
import com.realestate.domain.entity.Property;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.EngagementDtos.CreateInquiryRequest;
import com.realestate.repository.agreement.AgreementRepository;
import com.realestate.repository.engagement.InquiryConversationRepository;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.service.administration.AuditService;
import com.realestate.service.engagement.InquiryService;
import com.realestate.service.engagement.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgreementServiceTest {

    @Mock private AuditService auditService;
    @Mock private InquiryConversationRepository inquiryRepo;
    @Mock private PropertyRepository propertyRepo;
    @Mock private NotificationService notificationService;

    private AgreementService agreementService;
    private Map<UUID, CommissionAgreement> storeAgreements;
    private List<AgreementAcceptance> storeAcceptances;

    @BeforeEach
    void setUp() {
        storeAgreements = new LinkedHashMap<>();
        storeAcceptances = new ArrayList<>();
        AgreementRepository inMemRepo = new AgreementRepository() {
            public void saveAgreement(CommissionAgreement a) { storeAgreements.put(a.id(), a); }
            public Optional<CommissionAgreement> findAgreementById(UUID id) { return Optional.ofNullable(storeAgreements.get(id)); }
            public Optional<CommissionAgreement> findCurrentPublishedByType(String type) {
                return findVersionsByType(type).stream()
                        .filter(a -> "PUBLISHED".equalsIgnoreCase(a.status()))
                        .max(Comparator.comparing(a -> a.publishedAt() != null ? a.publishedAt() : a.createdAt()));
            }
            public List<CommissionAgreement> findVersionsByType(String type) {
                return storeAgreements.values().stream()
                        .filter(a -> type.equalsIgnoreCase(a.agreementType()))
                        .sorted(Comparator.comparing(CommissionAgreement::createdAt).reversed())
                        .toList();
            }
            public void saveAcceptance(AgreementAcceptance acc) { storeAcceptances.add(acc); }
            public Optional<AgreementAcceptance> findAcceptance(UUID uid, String type, String ver) {
                return storeAcceptances.stream()
                        .filter(a -> a.userId().equals(uid) && type.equalsIgnoreCase(a.agreementType())
                                && ver.equals(a.agreementVersion()))
                        .findFirst();
            }
            public List<AgreementAcceptance> findAcceptancesByUser(UUID uid) {
                return storeAcceptances.stream().filter(a -> a.userId().equals(uid)).toList();
            }
            public List<AgreementAcceptance> findAcceptancesByType(String type) {
                return storeAcceptances.stream().filter(a -> type.equalsIgnoreCase(a.agreementType())).toList();
            }
        };
        agreementService = new AgreementService(inMemRepo, auditService);
    }

    @Test
    void enforcesBuyerAcceptanceBeforeInquiryAndSupportsNewVersions() {
        UUID buyerId = UUID.randomUUID();
        UUID propId = UUID.randomUUID();
        UUID sellerUserId = UUID.randomUUID();
        Property prop = new Property(
                propId, UUID.randomUUID(), "Bole Villa", "Verified villa.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("5000000"), "ETB",
                4, 3, new BigDecimal("300"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Bole", "Bole", null,
                null, null, null, ListingStatus.PUBLISHED, Instant.now(), Instant.now());
        PropertySummaryRow row = new PropertySummaryRow(
                prop, sellerUserId, "Seller", "Seller", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.APPROVED, false);
        when(propertyRepo.findPublicSummaryById(propId)).thenReturn(Optional.of(row));

        InquiryService inquiryService = new InquiryService(inquiryRepo, propertyRepo, notificationService, auditService);
        inquiryService.setAgreementService(agreementService);

        assertThatThrownBy(() -> inquiryService.createInquiry(
                buyerId, new CreateInquiryRequest(propId, "Inquiry", "Interested")))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Buyer Commission Agreement");

        AgreementAcceptance acceptedV1 = agreementService.acceptCurrentAgreement(buyerId, "BUYER", "BUYER", propId, null);
        assertThat(acceptedV1.agreementVersion()).isEqualTo("1.0");
        assertThat(acceptedV1.commissionRate()).isEqualByComparingTo("0.02");
        assertThat(agreementService.hasAcceptedCurrentVersion(buyerId, "BUYER")).isTrue();

        CommissionAgreement draftV2 = agreementService.createDraftVersion(
                UUID.randomUUID(), "BUYER", "2.0", "Updated Buyer Agreement", "Updated", "Full text v2", new BigDecimal("0.025"));
        agreementService.publishVersion(UUID.randomUUID(), draftV2.id(), Instant.now());

        assertThat(agreementService.hasAcceptedCurrentVersion(buyerId, "BUYER")).isFalse();
        assertThat(agreementService.listMyAcceptances(buyerId)).hasSize(1);

        assertThatThrownBy(() -> agreementService.updateDraftVersion(
                UUID.randomUUID(), draftV2.id(), "Hacked", "Hacked", "Hacked", new BigDecimal("0.01")))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("immutable");
    }

    @Test
    void enforcesSellerAcceptanceBeforePublishing() {
        UUID sellerId = UUID.randomUUID();
        assertThatThrownBy(() -> agreementService.requireCurrentAcceptance(
                sellerId, "SELLER", "Please accept the BetNet Seller Commission Agreement before publishing a property."))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Seller Commission Agreement");

        agreementService.acceptCurrentAgreement(sellerId, "SELLER", "SELLER", null, null);
        assertThat(agreementService.hasAcceptedCurrentVersion(sellerId, "SELLER")).isTrue();
    }
}
