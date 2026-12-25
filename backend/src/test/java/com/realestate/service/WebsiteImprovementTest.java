package com.realestate.service;

import com.realestate.domain.entity.ContactMessage;
import com.realestate.domain.entity.Property;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PropertyDtos.PropertyRequest;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyRepository.SearchCriteria;
import com.realestate.service.auth.CredentialValidator;
import com.realestate.service.engagement.ContactMessageService;
import com.realestate.service.property.PropertySearchMatcher;
import com.realestate.service.property.PropertyService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest(properties = {
        "app.persistence.provider=inmemory",
        "app.storage.provider=local"
})
@ActiveProfiles("test")
class WebsiteImprovementTest {

    @Autowired
    private ContactMessageService contactMessageService;

    @Autowired
    private PropertyService propertyService;

    @Test
    void smartSearchHandlesTypoVariants() {
        Property debreBerhanHouse = new Property(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Modern Family Villa",
                "Spacious family home near Debre Berhan center.",
                PropertyType.HOUSE,
                ListingType.FOR_SALE,
                new BigDecimal("4500000"),
                "ETB",
                4,
                3,
                new BigDecimal("260"),
                "sqm",
                new BigDecimal("300"),
                new BigDecimal("220"),
                "Ethiopia",
                "Amhara",
                "Debre Berhan",
                "Kebele 04",
                "Atse Zerayakob",
                "Main Road",
                new BigDecimal("9.6801"),
                new BigDecimal("39.5326"),
                null,
                ListingStatus.PUBLISHED,
                Instant.now(),
                Instant.now()
        );
        PropertySummaryRow row = new PropertySummaryRow(
                debreBerhanHouse,
                UUID.randomUUID(),
                "Test Seller",
                "Test Seller",
                SellerType.OWNER,
                VerificationStatus.APPROVED,
                AccountStatus.ACTIVE,
                null,
                VerificationStatus.APPROVED,
                false
        );

        List<PropertySummaryRow> bySpelling = PropertySearchMatcher.rankAndFilter(
                List.of(row),
                new SearchCriteria("hous", "Debre Birhan", null, null, null, null, null, null, null, null, "newest")
        );
        assertFalse(bySpelling.isEmpty(), "Typo-tolerant search should match Debre Birhan and hous");
    }

    @Test
    void contactSubmissionValidatesAndPersists() {
        assertThrows(AppException.class, () -> contactMessageService.submit(
                null, "Abebe123", "abebe@example.com", "General Question", "Hello Bet Net team, I need help.", "test-ip-1"));
        assertThrows(AppException.class, () -> contactMessageService.submit(
                null, "Abebe Tesfaye", "bad-email", "General Question", "Hello Bet Net team, I need help.", "test-ip-2"));
        assertThrows(AppException.class, () -> contactMessageService.submit(
                null, "Abebe Tesfaye", "abebe@example.com", "General Question", "Too short", "test-ip-3"));

        ContactMessage saved = contactMessageService.submit(
                null,
                "Abebe Tesfaye",
                "abebe@example.com",
                "Property Inquiry Support",
                "Please help me verify my property listing documents.",
                "test-ip-4"
        );
        assertNotNull(saved.id());
        assertEquals("NEW", saved.status());

        ContactMessage updated = contactMessageService.updateStatus(
                saved.id(), "RESOLVED", "Responded to user", UUID.randomUUID());
        assertEquals("RESOLVED", updated.status());
    }

    @Test
    void strictCredentialValidationHandlesValidAndInvalidInputs() {
        assertEquals("Abebe Tesfaye", CredentialValidator.validateFullName("  Abebe   Tesfaye ", "fullName"));
        assertEquals("ደረጀ ተስፋዬ", CredentialValidator.validateFullName("ደረጀ ተስፋዬ", "fullName"));
        assertThrows(AppException.class, () -> CredentialValidator.validateFullName("Abebe123", "fullName"));
        assertThrows(AppException.class, () -> CredentialValidator.validateFullName("Abebe@!", "fullName"));

        assertEquals("user@betnet.et", CredentialValidator.normalizeEmail("  User@BetNet.ET "));
        assertThrows(AppException.class, () -> CredentialValidator.normalizeEmail("invalid-email"));

        assertEquals("0912345678", CredentialValidator.normalizePhone("0912345678"));
        assertEquals("0712345678", CredentialValidator.normalizePhone("0712345678"));
        assertEquals("+251912345678", CredentialValidator.normalizePhone("+251912345678"));
        assertEquals("+251712345678", CredentialValidator.normalizePhone("+251712345678"));
        assertThrows(AppException.class, () -> CredentialValidator.normalizePhone("0812345678"));
        assertThrows(AppException.class, () -> CredentialValidator.normalizePhone("09123abc78"));

        CredentialValidator.requireStrongPassword("BetNet@123", "password");
        assertThrows(AppException.class, () -> CredentialValidator.requireStrongPassword("weakpass", "password"));
        assertThrows(AppException.class, () -> CredentialValidator.requireStrongPassword("BETNET123!", "password"));
    }

    @Test
    void saleOnlyMarketplaceRejectsRentalSearchAndListings() {
        assertThrows(AppException.class, () -> propertyService.searchPublicProperties(
                new SearchCriteria(null, null, null, ListingType.FOR_RENT, null, null, null, null, null, null, "newest"),
                null, 0, 12));
        PropertyRequest rentalReq = new PropertyRequest(
                "Bole Apartment", "Spacious Bole apartment for sale testing.", PropertyType.APARTMENT,
                ListingType.FOR_RENT, new BigDecimal("5000000"), "ETB", 3, 2, new BigDecimal("120"), "sqm",
                null, null, "Ethiopia", "Addis Ababa", "Addis Ababa", "Bole", "Bole", "Main Street",
                null, null, null);
        assertThrows(AppException.class, () -> propertyService.createDraft(UUID.randomUUID(), rentalReq));
    }
}
