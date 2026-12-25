package com.realestate.service.property;

import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PropertyInspection;
import com.realestate.domain.entity.PropertyVerification;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.AdminPermissionCode;
import com.realestate.domain.enums.InspectionResult;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PropertyDtos.AssignInspectionRequest;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationDecisionRequest;
import com.realestate.presentation.dto.PropertyDtos.SubmitInspectionReportRequest;
import com.realestate.repository.property.PropertyInspectionRepository;
import com.realestate.repository.property.PropertyInspectionRepository.InspectionSummaryRow;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyVerificationRepository;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.seller.PrivateFileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PropertyVerificationAndInspectionTest {

    @Mock private PropertyVerificationRepository verificationRepository;
    @Mock private PropertyRepository propertyRepository;
    @Mock private PropertyInspectionRepository inspectionRepository;
    @Mock private PropertyService propertyService;
    @Mock private AuditService auditService;
    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PrivateFileStorageService storageService;

    private PropertyVerificationService verificationService;
    private InspectionService inspectionService;

    @BeforeEach
    void setUp() {
        verificationService = new PropertyVerificationService(
                verificationRepository, propertyRepository, inspectionRepository, propertyService, auditService);
        inspectionService = new InspectionService(
                inspectionRepository, propertyRepository, verificationRepository,
                userRepository, roleRepository, storageService, auditService, new ObjectMapper());
    }

    private PropertySummaryRow summaryRow(UUID ownerId, UUID propertyId) {
        Instant now = Instant.now();
        Property p = new Property(
                propertyId, UUID.randomUUID(), "Kirkos Apartment",
                "Verified two-bedroom apartment in central business corridor.",
                PropertyType.APARTMENT, ListingType.FOR_RENT, new BigDecimal("45000.00"), "ETB",
                2, 2, new BigDecimal("110"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Kirkos", "Kazanchis", null,
                null, null, null, ListingStatus.PENDING_REVIEW, now, now
        );
        return new PropertySummaryRow(
                p, ownerId, "Owner Name", "Owner Name", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.PENDING, false
        );
    }

    @Test
    void reviewerCannotApproveOwnPropertyOrRejectWithoutNotes() {
        UUID ownerId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        UUID verificationId = UUID.randomUUID();
        Instant now = Instant.now();

        PropertyVerification verification = new PropertyVerification(
                verificationId, propertyId, VerificationStatus.PENDING, null, null, false, null, now, now);
        when(verificationRepository.findById(verificationId)).thenReturn(Optional.of(verification));
        when(propertyRepository.findSummaryById(propertyId)).thenReturn(Optional.of(summaryRow(ownerId, propertyId)));

        assertThatThrownBy(() -> verificationService.decide(ownerId, verificationId,
                new PropertyVerificationDecisionRequest(VerificationStatus.APPROVED, false, "Self")))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);

        assertThatThrownBy(() -> verificationService.decide(reviewerId, verificationId,
                new PropertyVerificationDecisionRequest(VerificationStatus.REJECTED, false, "   ")))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Review notes are required");
    }

    @Test
    void verificationApprovalRequiresPassedInspectionWhenInspectionRequired() {
        UUID ownerId = UUID.randomUUID();
        UUID reviewerId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        UUID verificationId = UUID.randomUUID();
        Instant now = Instant.now();

        PropertyVerification verification = new PropertyVerification(
                verificationId, propertyId, VerificationStatus.PENDING, null, null, true, null, now, now);
        when(verificationRepository.findById(verificationId)).thenReturn(Optional.of(verification));
        when(propertyRepository.findSummaryById(propertyId)).thenReturn(Optional.of(summaryRow(ownerId, propertyId)));
        when(inspectionRepository.hasPassedInspection(propertyId)).thenReturn(false);

        assertThatThrownBy(() -> verificationService.decide(reviewerId, verificationId,
                new PropertyVerificationDecisionRequest(VerificationStatus.APPROVED, true, "Look good")))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("passed physical inspection");
    }

    @Test
    void inspectionAssignmentRejectsNonInspectorsAndEnforcesAssignedInspectorOwnership() {
        UUID adminId = UUID.randomUUID();
        UUID nonInspectorId = UUID.randomUUID();
        UUID inspectorA = UUID.randomUUID();
        UUID inspectorB = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        UUID inspectionId = UUID.randomUUID();
        Instant now = Instant.now();

        Property p = summaryRow(UUID.randomUUID(), propertyId).property();
        when(propertyRepository.findById(propertyId)).thenReturn(Optional.of(p));
        User nonInspector = new User(nonInspectorId, "Buyer", "buyer@example.com", null,
                "hash", AccountStatus.ACTIVE, null, null, now, now);
        when(userRepository.findById(nonInspectorId)).thenReturn(Optional.of(nonInspector));
        when(roleRepository.findRolesByUserId(nonInspectorId)).thenReturn(Set.of(RoleName.BUYER));

        assertThatThrownBy(() -> inspectionService.assignInspection(adminId,
                new AssignInspectionRequest(propertyId, nonInspectorId, null)))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("INSPECTOR role");

        PropertyInspection inspection = new PropertyInspection(
                inspectionId, propertyId, inspectorA, now, null, InspectionResult.SCHEDULED, null, "[]", now, now);
        InspectionSummaryRow row = new InspectionSummaryRow(
                inspection, "Kirkos Apartment", "Addis Ababa", "Inspector A", "insp@example.com");
        when(inspectionRepository.findSummaryById(inspectionId)).thenReturn(Optional.of(row));

        assertThatThrownBy(() -> inspectionService.submitReport(inspectorB, inspectionId,
                new SubmitInspectionReportRequest(InspectionResult.PASSED, "All measurements verified.", now), null))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);

        inspectionService.submitReport(inspectorA, inspectionId,
                new SubmitInspectionReportRequest(InspectionResult.PASSED, "All measurements verified.", now), null);
        verify(inspectionRepository).submitReport(
                eq(inspectionId), eq(now), eq(InspectionResult.PASSED), eq("All measurements verified."), eq("[]"), any());
    }

    @Test
    void inspectorAccessesOnlyPermittedPropertyInspections() {
        UUID inspectionId = UUID.randomUUID();
        UUID propertyId = UUID.randomUUID();
        UUID assignedInspector = UUID.randomUUID();
        UUID otherUser = UUID.randomUUID();
        Instant now = Instant.now();

        PropertyInspection inspection = new PropertyInspection(
                inspectionId, propertyId, assignedInspector, now, null, InspectionResult.PENDING, null, "[]", now, now);
        when(inspectionRepository.findSummaryById(inspectionId)).thenReturn(Optional.of(
                new InspectionSummaryRow(inspection, "Villa", "Addis Ababa", "Insp", "insp@example.com")));
        when(propertyRepository.findSummaryById(propertyId)).thenReturn(Optional.of(summaryRow(UUID.randomUUID(), propertyId)));

        assertThatThrownBy(() -> inspectionService.getPermittedInspection(
                otherUser, Set.<AdminPermissionCode>of(), inspectionId))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getStatus())
                .isEqualTo(HttpStatus.FORBIDDEN);
    }
}
