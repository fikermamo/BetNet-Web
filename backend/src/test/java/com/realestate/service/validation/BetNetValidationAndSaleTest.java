package com.realestate.service.validation;

import com.realestate.domain.entity.Property;
import com.realestate.domain.entity.PurchaseRequest;
import com.realestate.domain.entity.SaleTransaction;
import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.exception.AppException;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.sale.SaleTransactionRepository;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.administration.AuditService;
import com.realestate.service.auth.CredentialValidator;
import com.realestate.service.sale.SaleTransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BetNetValidationAndSaleTest {

    @Mock private SaleTransactionRepository saleRepository;
    @Mock private PropertyRepository propertyRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditService auditService;

    @Test
    void validatesEnglishAndAmharicFullNamesAndRejectsInvalidOnes() {
        assertThat(CredentialValidator.validateFullName("  Abebe   Tesfaye ", "fullName")).isEqualTo("Abebe Tesfaye");
        assertThat(CredentialValidator.validateFullName("ደረጀ ተስፋዬ", "fullName")).isEqualTo("ደረጀ ተስፋዬ");
        assertThat(CredentialValidator.validateFullName("O'Connor-Bekele", "fullName")).isEqualTo("O'Connor-Bekele");

        assertThatThrownBy(() -> CredentialValidator.validateFullName("Abebe123", "fullName"))
                .isInstanceOf(AppException.class)
                .hasMessage("Full name must contain letters and valid name separators only.");
        assertThatThrownBy(() -> CredentialValidator.validateFullName("123456", "fullName"))
                .isInstanceOf(AppException.class);
        assertThatThrownBy(() -> CredentialValidator.validateFullName("   ", "fullName"))
                .isInstanceOf(AppException.class);
    }

    @Test
    void validatesEthiopianMobileNumbersStrictly() {
        assertThat(CredentialValidator.normalizePhone("0912345678")).isEqualTo("0912345678");
        assertThat(CredentialValidator.normalizePhone("0712345678")).isEqualTo("0712345678");
        assertThat(CredentialValidator.normalizePhone("+251998765432")).isEqualTo("+251998765432");
        assertThat(CredentialValidator.normalizePhone("+251798765432")).isEqualTo("+251798765432");

        for (String invalid : new String[]{"0812345678", "091234567", "+25191234567", "0912 345678", "++251912345678", "abc"}) {
            assertThatThrownBy(() -> CredentialValidator.normalizePhone(invalid))
                    .isInstanceOf(AppException.class)
                    .hasMessage("Enter a valid Ethiopian mobile number: 09XXXXXXXX, 07XXXXXXXX, +2519XXXXXXXX, or +2517XXXXXXXX.");
        }
    }

    @Test
    void validatesStrongPasswordsAndRejectsWeakPasswords() {
        CredentialValidator.requireStrongPassword("BetNet@123", "password");

        for (String weak : new String[]{"betnet123!", "BETNET123!", "Betnet123", "Bn@123", "        "}) {
            assertThatThrownBy(() -> CredentialValidator.requireStrongPassword(weak, "password"))
                    .isInstanceOf(AppException.class)
                    .hasMessage("Password must contain at least 8 characters, one uppercase letter, one lowercase letter, and one special character.");
        }
    }

    @Test
    void validatesLocationsAndPropertyTitlesAndDescriptions() {
        assertThat(CredentialValidator.validateLocation("Debre Berhan", "city", true)).isEqualTo("Debre Berhan");
        assertThat(CredentialValidator.validateLocation("ደብረ ብርሃን", "city", true)).isEqualTo("ደብረ ብርሃን");
        assertThatThrownBy(() -> CredentialValidator.validateLocation("Bole123", "city", true))
                .isInstanceOf(AppException.class)
                .hasMessage("Enter a valid location using letters and spaces.");

        assertThat(CredentialValidator.validatePropertyTitle("ዘመናዊ ቤት")).isEqualTo("ዘመናዊ ቤት");
        assertThatThrownBy(() -> CredentialValidator.validatePropertyTitle("12345"))
                .isInstanceOf(AppException.class);
        assertThat(CredentialValidator.validatePropertyDescription("Modern 3 bedroom villa near Bole Medhanialem."))
                .contains("Modern 3 bedroom");
    }

    @Test
    void computesTwoPercentCommissionAndPreventsDuplicatePaymentConfirmation() {
        SaleTransactionService service = new SaleTransactionService(saleRepository, propertyRepository, userRepository, auditService);
        UUID buyerId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        UUID propId = UUID.randomUUID();

        Property prop = new Property(
                propId, UUID.randomUUID(), "Modern Family House", "Spacious family home in Bole.",
                PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("5000000"), "ETB",
                4, 3, new BigDecimal("350"), "sqm", null, null,
                "Ethiopia", "Addis Ababa", "Addis Ababa", "Bole", "Bole", null,
                null, null, null, ListingStatus.PUBLISHED, Instant.now(), Instant.now()
        );
        PropertySummaryRow row = new PropertySummaryRow(
                prop, sellerId, "Verified Seller", "Verified Seller", SellerType.OWNER,
                VerificationStatus.APPROVED, AccountStatus.ACTIVE, null, VerificationStatus.APPROVED, false);
        User buyer = new User(buyerId, "Abebe Tesfaye", "abebe@example.com", "0912345678",
                "hash", AccountStatus.ACTIVE, Instant.now(), null, Instant.now(), Instant.now());

        when(propertyRepository.findSummaryById(propId)).thenReturn(Optional.of(row));
        when(userRepository.findById(buyerId)).thenReturn(Optional.of(buyer));
        when(saleRepository.getCommissionRate()).thenReturn(new BigDecimal("0.02"));

        PurchaseRequest pr = service.createPurchaseRequest(buyerId, propId, new BigDecimal("5000000"), "Standard transfer");
        assertThat(pr.status()).isEqualTo("PENDING");

        when(saleRepository.findPurchaseRequestById(pr.id())).thenReturn(Optional.of(pr));
        when(saleRepository.findTransactionByPurchaseRequestId(pr.id())).thenReturn(Optional.empty());

        SaleTransaction tx = service.acceptPurchaseRequest(sellerId, pr.id(), "Agreed");
        assertThat(tx.commissionAmount()).isEqualByComparingTo("100000.00");
        assertThat(tx.estimatedSellerProceeds()).isEqualByComparingTo("4900000.00");
        assertThat(tx.settledAmount()).isEqualByComparingTo("0.00");

        when(saleRepository.findTransactionById(tx.id())).thenReturn(Optional.of(tx));
        SaleTransaction paid = service.initiateBuyerPayment(buyerId, tx.id(), "DEMO_GATEWAY", "DEMO-REF-1");
        assertThat(paid.paymentStatus()).isEqualTo("PENDING");
        assertThat(paid.paymentMode()).isEqualTo("DEMO");

        when(saleRepository.findTransactionById(tx.id())).thenReturn(Optional.of(paid));
        SaleTransaction confirmed = service.adminUpdatePaymentStatus(UUID.randomUUID(), tx.id(), true, "Demo verified");
        assertThat(confirmed.paymentStatus()).isEqualTo("CONFIRMED");

        when(saleRepository.findTransactionById(tx.id())).thenReturn(Optional.of(confirmed));
        assertThatThrownBy(() -> service.adminUpdatePaymentStatus(UUID.randomUUID(), tx.id(), true, "Dup"))
                .isInstanceOf(AppException.class)
                .hasMessageContaining("Duplicate payment confirmation");

        SaleTransaction settled = service.adminCompleteTransferAndSettle(UUID.randomUUID(), tx.id(), null, "Settled");
        assertThat(settled.settlementStatus()).isEqualTo("SETTLED");
        assertThat(settled.settledAmount()).isEqualByComparingTo("4900000.00");
        assertThat(settled.status()).isEqualTo("COMPLETED");
    }
}
