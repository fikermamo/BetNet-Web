package com.realestate.service.seller;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.SellerVerificationDocument;
import com.realestate.domain.entity.SellerVerificationHistory;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.SellerDtos.SellerProfileRequest;
import com.realestate.presentation.dto.SellerDtos.SellerProfileView;
import com.realestate.presentation.dto.SellerDtos.SellerRequirementsView;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationDecisionRequest;
import com.realestate.repository.seller.SellerDocumentRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.seller.SellerVerificationHistoryRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.service.administration.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SellerServiceAndStorageTest {

    @TempDir
    Path tempStorageDir;

    @Mock private SellerProfileRepository sellerProfileRepository;
    @Mock private SellerDocumentRepository sellerDocumentRepository;
    @Mock private SellerVerificationHistoryRepository historyRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private AuditService auditService;

    private PrivateFileStorageService storageService;
    private SellerService sellerService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getStorage().setPrivateDir(tempStorageDir.toString());
        storageService = new PrivateFileStorageService(props);
        sellerService = new SellerService(
                sellerProfileRepository, sellerDocumentRepository, historyRepository,
                roleRepository, storageService, props, auditService);
    }

    @Test
    void storageAcceptsValidPdfAndRejectsSpoofedContentOrExecutableExtension() {
        UUID sellerId = UUID.randomUUID();
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "id-card.pdf", "application/pdf", "%PDF-1.7\ncontent".getBytes());
        PrivateFileStorageService.StoredFile stored = storageService.storeSellerDocument(sellerId, validPdf);
        assertThat(stored.privateFileKey()).startsWith("seller-docs/" + sellerId + "/");
        assertThat(stored.detectedContentType()).isEqualTo("application/pdf");

        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "<html>not a pdf</html>".getBytes());
        assertThatThrownBy(() -> storageService.storeSellerDocument(sellerId, spoofedPdf))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("does not match");

        MockMultipartFile scriptFile = new MockMultipartFile(
                "file", "malware.html", "text/html", "<html></html>".getBytes());
        assertThatThrownBy(() -> storageService.storeSellerDocument(sellerId, scriptFile))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Only PDF, PNG, and JPG/JPEG");
    }

    @Test
    void onboardingCreatesProfileAndGrantsSellerRole() {
        UUID userId = UUID.randomUUID();
        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        SellerProfileView view = sellerService.createOrUpdateProfile(userId, new SellerProfileRequest(
                SellerType.AGENT, "Addis Homes Agency", "Licensed residential brokerage", "BR-102", "LIC-44"));

        assertThat(view.verificationStatus()).isEqualTo(VerificationStatus.NOT_SUBMITTED);
        assertThat(view.sellerType()).isEqualTo(SellerType.AGENT);
        verify(roleRepository).assignRole(eq(userId), eq(RoleName.SELLER), any());
        verify(sellerProfileRepository).insert(any(SellerProfile.class));
    }

    @Test
    void adminCannotApproveOwnSellerProfileAndMustSupplyNotesForRejection() {
        UUID ownerUserId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();

        SellerProfile profile = new SellerProfile(
                sellerId, ownerUserId, SellerType.OWNER, "Owner", null, null, null,
                VerificationStatus.PENDING, null, null, null, Instant.now(), Instant.now());
        when(sellerProfileRepository.findById(sellerId)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> sellerService.decideVerification(
                ownerUserId, sellerId, new SellerVerificationDecisionRequest(VerificationStatus.APPROVED, "self")))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThatThrownBy(() -> sellerService.decideVerification(
                reviewerId, sellerId, new SellerVerificationDecisionRequest(VerificationStatus.REJECTED, "  ")))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        when(sellerDocumentRepository.countBySellerId(sellerId)).thenReturn(1L);
        when(sellerDocumentRepository.findBySellerId(sellerId)).thenReturn(List.of());
        when(sellerProfileRepository.findById(sellerId)).thenReturn(Optional.of(profile));

        sellerService.decideVerification(
                reviewerId, sellerId, new SellerVerificationDecisionRequest(VerificationStatus.APPROVED, "Verified ID"));

        verify(sellerProfileRepository).updateVerificationDecision(
                eq(sellerId), eq(VerificationStatus.APPROVED), eq("Verified ID"), eq(reviewerId), any());
    }

    @Test
    void unauthorizedBuyerCannotDownloadAnotherSellersPrivateDocument() {
        UUID sellerOwnerId = UUID.randomUUID();
        UUID randomOtherUserId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID docId = UUID.randomUUID();

        MockMultipartFile validPng = new MockMultipartFile(
                "file", "id.png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
        PrivateFileStorageService.StoredFile stored = storageService.storeSellerDocument(sellerId, validPng);

        SellerVerificationDocument doc = new SellerVerificationDocument(
                docId, sellerId, DocumentType.NATIONAL_ID, "id.png", "image/png", 8,
                stored.privateFileKey(), VerificationStatus.PENDING, null, null,
                Instant.now(), null, Instant.now());
        SellerProfile profile = new SellerProfile(
                sellerId, sellerOwnerId, SellerType.OWNER, "Owner", null, null, null,
                VerificationStatus.PENDING, null, null, null, Instant.now(), Instant.now());

        when(sellerDocumentRepository.findById(docId)).thenReturn(Optional.of(doc));
        when(sellerProfileRepository.findById(sellerId)).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> sellerService.loadDocumentForDownload(randomOtherUserId, Set.of(), docId))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);

        SellerService.AuthorizedDocumentDownload reviewerDownload = sellerService.loadDocumentForDownload(
                randomOtherUserId, Set.of(AdminPermissionCode.REVIEW_SELLER), docId);
        assertThat(reviewerDownload.resource().exists()).isTrue();
    }

    @Test
    void submitVerificationEnforcesConfigurableDocumentsPerSellerTypeAndRecordsHistory() {
        UUID userId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        SellerProfile companyProfile = new SellerProfile(
                sellerId, userId, SellerType.COMPANY, "Addis Estates PLC", "Brokerage", "BR-900", "LIC-12",
                VerificationStatus.NOT_SUBMITTED, null, null, null, Instant.now(), Instant.now());

        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(companyProfile));
        when(sellerProfileRepository.findById(sellerId)).thenReturn(Optional.of(companyProfile));

        SellerVerificationDocument onlyId = new SellerVerificationDocument(
                UUID.randomUUID(), sellerId, DocumentType.PASSPORT, "passport.pdf", "application/pdf", 10,
                "seller-docs/k1", VerificationStatus.PENDING, null, null, Instant.now(), null, Instant.now());
        when(sellerDocumentRepository.findBySellerId(sellerId)).thenReturn(List.of(onlyId));

        SellerRequirementsView incomplete = sellerService.getRequirementsSummary(userId, null);
        assertThat(incomplete.readyToSubmit()).isFalse();
        assertThat(incomplete.missingDocumentTypes()).containsExactly(DocumentType.BUSINESS_REGISTRATION);

        assertThatThrownBy(() -> sellerService.submitVerificationApplication(userId))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("BUSINESS_REGISTRATION");

        SellerVerificationDocument bizReg = new SellerVerificationDocument(
                UUID.randomUUID(), sellerId, DocumentType.BUSINESS_REGISTRATION, "reg.pdf", "application/pdf", 10,
                "seller-docs/k2", VerificationStatus.PENDING, null, null, Instant.now(), null, Instant.now());
        when(sellerDocumentRepository.findBySellerId(sellerId)).thenReturn(List.of(onlyId, bizReg));

        SellerProfile pendingProfile = new SellerProfile(
                sellerId, userId, SellerType.COMPANY, "Addis Estates PLC", "Brokerage", "BR-900", "LIC-12",
                VerificationStatus.PENDING, null, null, null, Instant.now(), Instant.now());
        when(sellerProfileRepository.findById(sellerId)).thenReturn(Optional.of(pendingProfile));

        SellerProfileView submitted = sellerService.submitVerificationApplication(userId);
        assertThat(submitted.verificationStatus()).isEqualTo(VerificationStatus.PENDING);
        verify(historyRepository).insert(any(SellerVerificationHistory.class));
    }

    @Test
    void sellerCanReplaceAndDeleteOwnUnapprovedDocumentsWithOwnershipAndStatusChecks() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        SellerProfile pendingProfile = new SellerProfile(
                sellerId, userId, SellerType.OWNER, "Owner Name", "Bio", null, null,
                VerificationStatus.PENDING, null, null, null, Instant.now(), Instant.now());

        MockMultipartFile initialPdf = new MockMultipartFile(
                "file", "old-id.pdf", "application/pdf", "%PDF-1.7\nold".getBytes());
        PrivateFileStorageService.StoredFile storedOld = storageService.storeSellerDocument(sellerId, initialPdf);
        UUID docId = UUID.randomUUID();
        SellerVerificationDocument existing = new SellerVerificationDocument(
                docId, sellerId, DocumentType.NATIONAL_ID, "old-id.pdf", "application/pdf",
                storedOld.fileSizeBytes(), storedOld.privateFileKey(), VerificationStatus.PENDING,
                null, null, Instant.now(), null, Instant.now());

        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(pendingProfile));
        when(sellerDocumentRepository.findById(docId)).thenReturn(Optional.of(existing));

        MockMultipartFile replacementPdf = new MockMultipartFile(
                "file", "new-id.pdf", "application/pdf", "%PDF-1.7\nnew".getBytes());
        var replaced = sellerService.replaceVerificationDocument(userId, docId, replacementPdf);

        assertThat(replaced.documentType()).isEqualTo(DocumentType.NATIONAL_ID);
        assertThat(replaced.originalFilename()).isEqualTo("new-id.pdf");
        verify(sellerDocumentRepository).deleteByIdAndSellerId(docId, sellerId);
        assertThat(java.nio.file.Files.exists(
                tempStorageDir.resolve(storedOld.privateFileKey()))).isFalse();

        UUID otherUserId = UUID.randomUUID();
        SellerProfile otherProfile = new SellerProfile(
                UUID.randomUUID(), otherUserId, SellerType.OWNER, "Other", "Bio", null, null,
                VerificationStatus.NOT_SUBMITTED, null, null, null, Instant.now(), Instant.now());
        when(sellerProfileRepository.findByUserId(otherUserId)).thenReturn(Optional.of(otherProfile));
        assertThatThrownBy(() -> sellerService.deleteVerificationDocument(otherUserId, docId))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.FORBIDDEN);

        SellerProfile approvedProfile = new SellerProfile(
                sellerId, userId, SellerType.OWNER, "Owner Name", "Bio", null, null,
                VerificationStatus.APPROVED, null, UUID.randomUUID(), Instant.now(), Instant.now(), Instant.now());
        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(approvedProfile));
        assertThatThrownBy(() -> sellerService.deleteVerificationDocument(userId, docId))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.BAD_REQUEST);

        when(sellerProfileRepository.findByUserId(userId)).thenReturn(Optional.of(pendingProfile));
        sellerService.deleteVerificationDocument(userId, docId);
        verify(auditService).record(eq(userId), eq("SELLER_DOCUMENT_DELETED"), eq("SELLER_VERIFICATION_DOCUMENT"), eq(docId), any());
    }
}
