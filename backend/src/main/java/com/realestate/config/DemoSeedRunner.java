package com.realestate.config;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.RegistrationRoleOption;
import com.realestate.domain.enums.RoleName;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.dto.AuthDtos.RegisterRequest;
import com.realestate.presentation.dto.AuthDtos.RegistrationResultView;
import com.realestate.presentation.dto.PropertyDtos.PropertyCardView;
import com.realestate.presentation.dto.PropertyDtos.PropertyDetailView;
import com.realestate.presentation.dto.PropertyDtos.PropertyImageView;
import com.realestate.presentation.dto.PropertyDtos.PropertyRequest;
import com.realestate.presentation.dto.PropertyDtos.PropertyVerificationDecisionRequest;
import com.realestate.presentation.dto.SellerDtos.SellerProfileRequest;
import com.realestate.presentation.dto.SellerDtos.SellerProfileView;
import com.realestate.presentation.dto.SellerDtos.SellerRequirementsView;
import com.realestate.presentation.dto.SellerDtos.SellerVerificationDecisionRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.InitiatePaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PaymentView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PlanView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubmitManualPaymentRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubscriptionView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.UpdateBankAccountRequest;
import com.realestate.repository.user.UserRepository;
import com.realestate.service.agreement.AgreementService;
import com.realestate.service.auth.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import com.realestate.service.payment.PaymentService;
import com.realestate.service.property.PropertyService;
import com.realestate.service.property.PropertyVerificationService;
import com.realestate.service.seller.SellerService;
import com.realestate.service.subscription.SubscriptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Development-only sample data seeder for the Bet Net demo seller account and 18 researched
 * Ethiopian property listings. Activated strictly under the 'dev' profile when
 * BETNET_DEMO_SELLER_PASSWORD is supplied via environment variable (never stored in code or Git).
 */
@Component
@Profile("dev")
@Order(10)
@ConditionalOnProperty(prefix = "app.demo-seed", name = "enabled", havingValue = "true")
public class DemoSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeedRunner.class);

    private static final byte[] MINIMAL_VALID_PDF =
            "%PDF-1.7\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    public enum TargetOutcome {
        APPROVED_PUBLISHED,
        PENDING_REVIEW,
        DRAFT,
        REJECTED
    }

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final AuthService authService;
    private final SellerService sellerService;
    private final SubscriptionService subscriptionService;
    private final PaymentService paymentService;
    private final PropertyService propertyService;
    private final PropertyVerificationService propertyVerificationService;
    private AgreementService agreementService;

    @Autowired(required = false)
    public void setAgreementService(AgreementService agreementService) {
        this.agreementService = agreementService;
    }

    public DemoSeedRunner(AppProperties appProperties,
                          UserRepository userRepository,
                          AuthService authService,
                          SellerService sellerService,
                          SubscriptionService subscriptionService,
                          PaymentService paymentService,
                          PropertyService propertyService,
                          PropertyVerificationService propertyVerificationService) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.authService = authService;
        this.sellerService = sellerService;
        this.subscriptionService = subscriptionService;
        this.paymentService = paymentService;
        this.propertyService = propertyService;
        this.propertyVerificationService = propertyVerificationService;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedDemoPortfolio();
    }

    public int seedDemoPortfolio() {
        AppProperties.DemoSeed cfg = appProperties.getDemoSeed();
        String rawPassword = cfg.getSellerPassword();
        if (rawPassword == null || rawPassword.isBlank()) {
            log.info("Demo dataset seeding skipped: BETNET_DEMO_SELLER_PASSWORD is not configured.");
            return 0;
        }

        String email = cfg.getSellerEmail().trim().toLowerCase(Locale.ROOT);
        String displayName = cfg.getSellerDisplayName().trim();

        UUID sellerUserId = ensureDemoSellerAccount(email, rawPassword, displayName);
        if (agreementService != null) {
            agreementService.acceptCurrentAgreement(sellerUserId, "SELLER", "SELLER", null, null);
        }
        SellerProfileView sellerProfile = ensureDemoSellerProfileAndDocs(sellerUserId, displayName);
        UUID reviewerAdminId = resolveReviewerAdminId(sellerUserId);

        if (reviewerAdminId != null) {
            if (sellerProfile.verificationStatus() != VerificationStatus.APPROVED) {
                sellerService.decideVerification(
                        reviewerAdminId,
                        sellerProfile.id(),
                        new SellerVerificationDecisionRequest(
                                VerificationStatus.APPROVED,
                                "Demo seller company verification documents reviewed and approved."
                        )
                );
            }
            ensureEligibleSubscriptionForTenListings(sellerUserId, reviewerAdminId);
        } else {
            log.warn("No active ADMIN user found; keeping demo seller and properties in pending review until an admin approves them.");
        }

        Map<String, PropertyCardView> existingByTitle = propertyService.listMyProperties(sellerUserId, null, 0, 50)
                .items().stream()
                .collect(Collectors.toMap(PropertyCardView::title, Function.identity(), (a, b) -> a));

        int createdCount = 0;
        int publishedCount = 0;
        for (PropertySeedSpec spec : curatedEthiopianProperties()) {
            PropertyCardView existing = existingByTitle.get(spec.title());
            UUID propertyId;
            if (existing == null) {
                PropertyDetailView created = propertyService.createDraft(sellerUserId, spec.toRequest());
                propertyId = created.summary().id();

                propertyService.uploadImage(sellerUserId, propertyId, loadImageMultipart(spec.imageFilename()), true);
                propertyService.uploadDocument(
                        sellerUserId,
                        propertyId,
                        spec.documentType(),
                        new InMemoryMultipartFile("file", spec.documentFilename(), "application/pdf", MINIMAL_VALID_PDF)
                );

                if (spec.targetOutcome() != TargetOutcome.DRAFT) {
                    propertyService.submitForReview(sellerUserId, propertyId);
                }
                createdCount++;
            } else {
                propertyId = existing.id();
                syncSeededPrimaryImage(sellerUserId, propertyId, spec.imageFilename());
                if (existing.listingStatus() != ListingStatus.PENDING_REVIEW) {
                    if (existing.listingStatus() == ListingStatus.PUBLISHED) {
                        publishedCount++;
                    }
                    continue;
                }
            }

            if (reviewerAdminId != null
                    && (spec.targetOutcome() == TargetOutcome.APPROVED_PUBLISHED
                    || spec.targetOutcome() == TargetOutcome.REJECTED)) {
                PropertyDetailView detail = propertyService.getAdminPropertyDetail(propertyId);
                if (detail.latestVerification() != null
                        && detail.latestVerification().verificationStatus() == VerificationStatus.PENDING) {
                    UUID verificationId = detail.latestVerification().id();
                    if (spec.targetOutcome() == TargetOutcome.APPROVED_PUBLISHED) {
                        propertyVerificationService.decide(
                                reviewerAdminId,
                                verificationId,
                                new PropertyVerificationDecisionRequest(
                                        VerificationStatus.APPROVED,
                                        false,
                                        "Supporting deed, property photos, and pricing benchmark verified for publication."
                                )
                        );
                        propertyService.changeListingStatusBySeller(sellerUserId, propertyId, ListingStatus.PUBLISHED);
                        publishedCount++;
                    } else {
                        propertyVerificationService.decide(
                                reviewerAdminId,
                                verificationId,
                                new PropertyVerificationDecisionRequest(
                                        VerificationStatus.REJECTED,
                                        false,
                                        "Sample administrative rejection: commercial site clearance requires updated municipal endorsement."
                                )
                        );
                    }
                }
            }
        }

        log.info("Demo seed check completed for {} (created={} new, published={}/10 approved target, catalogSize={}).",
                email, createdCount, publishedCount, existingByTitle.size() + createdCount);
        return createdCount;
    }

    private UUID resolveReviewerAdminId(UUID sellerUserId) {
        return userRepository.findUsers(null, RoleName.ADMIN, AccountStatus.ACTIVE, 0, 10).stream()
                .map(User::id)
                .filter(id -> !id.equals(sellerUserId))
                .findFirst()
                .orElse(null);
    }

    private void ensureEligibleSubscriptionForTenListings(UUID sellerUserId, UUID adminUserId) {
        SubscriptionView current = subscriptionService.getCurrentSubscription(sellerUserId);
        if (current != null
                && current.subscriptionStatus() == SubscriptionStatus.ACTIVE
                && current.maxActiveListings() >= 10) {
            return;
        }
        PlanView eligiblePlan = subscriptionService.listActivePlans().stream()
                .filter(p -> p.maxActiveListings() >= 10)
                .min(Comparator.comparingInt(PlanView::maxActiveListings))
                .orElse(null);
        if (eligiblePlan == null) {
            log.warn("No active subscription plan with >=10 listing capacity found; published listings may hit quota.");
            return;
        }
        if (paymentService.getActiveBankAccount().isEmpty()) {
            paymentService.upsertBankAccount(adminUserId, new UpdateBankAccountRequest(
                    "Commercial Bank of Ethiopia",
                    "Bet Net Real Estate Marketplace",
                    "1000000000000",
                    null,
                    "Include your Bet Net payment reference in the transfer narration.",
                    true
            ));
        }
        PaymentView payment = paymentService.initiatePayment(
                sellerUserId,
                new InitiatePaymentRequest(eligiblePlan.id(), null, PaymentService.BANK_TRANSFER_PROVIDER)
        );
        paymentService.submitManualPayment(
                sellerUserId,
                payment.id(),
                new SubmitManualPaymentRequest(
                        "Bet Net Demo Seller",
                        "DEMO-BANK-TX-" + payment.transactionReference(),
                        eligiblePlan.price(),
                        Instant.now()
                ),
                new InMemoryMultipartFile("receipt", "demo-bank-receipt.pdf", "application/pdf", MINIMAL_VALID_PDF)
        );
        paymentService.verifyPayment(adminUserId, payment.id(), "Demo dev seed manual verification");
    }

    private UUID ensureDemoSellerAccount(String email, String rawPassword, String displayName) {
        User existing = userRepository.findByEmail(email).orElse(null);
        if (existing != null) {
            return existing.id();
        }
        RegistrationResultView reg = authService.registerWithVerification(new RegisterRequest(
                displayName,
                email,
                null,
                rawPassword,
                rawPassword,
                RegistrationRoleOption.SELLER
        ));
        UUID userId = reg.account().id();
        if (reg.account().accountStatus() != AccountStatus.ACTIVE) {
            userRepository.markEmailVerified(userId, Instant.now());
        }
        return userId;
    }

    private SellerProfileView ensureDemoSellerProfileAndDocs(UUID userId, String displayName) {
        SellerProfileView profile = sellerService.findMyProfile(userId)
                .orElseGet(() -> sellerService.createOrUpdateProfile(userId, new SellerProfileRequest(
                        SellerType.COMPANY,
                        displayName,
                        "Verified Ethiopian brokerage demo portfolio showcasing houses, apartments, townhouses, residential plots, and commercial properties for sale across Addis Ababa, Adama, Hawassa, and Bahir Dar.",
                        "ET-AA-COM-2026-018",
                        "BRK-LIC-2026-091"
                )));

        SellerRequirementsView reqs = sellerService.getRequirementsSummary(userId, SellerType.COMPANY);
        for (DocumentType missing : reqs.missingDocumentTypes()) {
            String docName = "demo-" + missing.name().toLowerCase(Locale.ROOT) + ".pdf";
            sellerService.uploadVerificationDocument(
                    userId,
                    missing,
                    new InMemoryMultipartFile("file", docName, "application/pdf", MINIMAL_VALID_PDF)
            );
        }

        if (profile.verificationStatus() == VerificationStatus.NOT_SUBMITTED) {
            profile = sellerService.submitVerificationApplication(userId);
        }
        return profile;
    }

    private MultipartFile loadImageMultipart(String filename) {
        ClassPathResource res = new ClassPathResource("demo-media/images/" + filename);
        String contentType = filename.toLowerCase(Locale.ROOT).endsWith(".png")
                ? "image/png"
                : "image/jpeg";
        try (InputStream in = res.getInputStream()) {
            return new InMemoryMultipartFile("file", filename, contentType, in.readAllBytes());
        } catch (IOException ex) {
            throw new IllegalStateException("Missing demo image resource: demo-media/images/" + filename, ex);
        }
    }

    private void syncSeededPrimaryImage(UUID sellerUserId, UUID propertyId, String expectedFilename) {
        PropertyDetailView detail = propertyService.getOwnedPropertyDetail(sellerUserId, propertyId);
        if (detail == null || detail.images() == null) {
            return;
        }
        boolean alreadyPrimary = detail.images().stream()
                .anyMatch(img -> img.primary() && expectedFilename.equals(img.originalFilename()));
        if (alreadyPrimary) {
            return;
        }
        List<PropertyImageView> previousImages = List.copyOf(detail.images());
        propertyService.uploadImage(sellerUserId, propertyId, loadImageMultipart(expectedFilename), true);
        for (PropertyImageView oldImg : previousImages) {
            propertyService.deleteImage(sellerUserId, oldImg.id());
        }
    }

    static List<PropertySeedSpec> curatedEthiopianProperties() {
        return List.of(
                // 5 Houses (4 Approved/Published, 1 Pending)
                new PropertySeedSpec(
                        "Bole Michael G+1 Residential Compound House",
                        "G+1 residential villa in Bole Michael with 3 bedrooms, 2 bathrooms, 3-room service quarter, small private garden, and parking for 4 vehicles inside a gated residential compound. Public listing benchmark source: realethio.com (researched 2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("39000000.00"),
                        3, 2, new BigDecimal("167.00"), new BigDecimal("167.00"), new BigDecimal("210.00"),
                        "Addis Ababa", "Addis Ababa", "Bole", "Bole Michael",
                        "Bole Michael residential compound [Illustrative street]",
                        "house_bole_compound.jpg", DocumentType.TITLE_DEED, "bole-michael-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "CMC Meri Compound Residence and Development Lot",
                        "Expansive 1,350 sqm CMC Meri residential compound facing 20m and 10m access roads with connected municipal water and power plus existing living structure. Bedroom and bathroom counts marked illustrative. Source: realethio.com (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("60000000.00"),
                        4, 3, new BigDecimal("1350.00"), new BigDecimal("1350.00"), new BigDecimal("280.00"),
                        "Addis Ababa", "Addis Ababa", "Yeka", "CMC Meri",
                        "CMC Meri dual-road frontage [Illustrative street]",
                        "house_cmc_compound.jpg", DocumentType.TITLE_DEED, "cmc-meri-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Ayat 2-Bedroom Villa Bungalow",
                        "Compact modern 75 sqm 2-bedroom single-level villa bungalow in Ayat featuring living room, fitted kitchen, 1 bathroom, and 1 private parking bay. Public listing source: ethiopiapropertycentre.com (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("8500000.00"),
                        2, 1, new BigDecimal("75.00"), new BigDecimal("75.00"), new BigDecimal("75.00"),
                        "Addis Ababa", "Addis Ababa", "Lemi Kura", "Ayat",
                        "Ayat Zone residential block [Illustrative street]",
                        "house_ayat_bungalow.jpg", DocumentType.TITLE_DEED, "ayat-bungalow-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Adama Central 3-Bedroom Villa House",
                        "Modern 3-bedroom residential villa covering roughly 200 sqm in Adama with 2 bathrooms, tiled living hall, service kitchen, and gated courtyard. Public listing source: realethio.com (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("10500000.00"),
                        3, 2, new BigDecimal("200.00"), new BigDecimal("200.00"), new BigDecimal("145.00"),
                        "Oromia", "Adama", "Adama Center", "Central Adama",
                        "Main corridor residential quarter, Adama [Illustrative street]",
                        "house_adama_villa.jpg", DocumentType.TITLE_DEED, "adama-villa-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Bahir Dar Lake Tana Corridor 3-Bedroom Villa",
                        "Family villa near the Lake Tana residential corridor in Bahir Dar offering 3 bedrooms, courtyard parking, and mature compound greenery. Bathroom count illustrative within 16M-19M ETB public listing range. Source: jiji.com.et (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("16500000.00"),
                        3, 2, new BigDecimal("250.00"), new BigDecimal("250.00"), new BigDecimal("175.00"),
                        "Amhara", "Bahir Dar", "Bahir Dar", "Lake Tana Corridor",
                        "Lakefront avenue residential zone, Bahir Dar [Illustrative street]",
                        "house_bahirdar_villa.jpg", DocumentType.TITLE_DEED, "bahirdar-villa-deed.pdf", TargetOutcome.PENDING_REVIEW
                ),

                // 4 Apartments (2 Approved/Published, 1 Pending, 1 Draft)
                new PropertySeedSpec(
                        "Bole Brass Finished 3-Bedroom Apartment",
                        "Spacious 200 sqm luxury 3-bedroom apartment in Bole Brass featuring 3 bathrooms, elevator access, backup generator, and dedicated underground parking. Public market benchmark: ethiopiapropertyfinder.com (2026-12-20).",
                        PropertyType.APARTMENT, ListingType.FOR_SALE, new BigDecimal("35350000.00"),
                        3, 3, new BigDecimal("200.00"), null, new BigDecimal("200.00"),
                        "Addis Ababa", "Addis Ababa", "Bole", "Bole Brass",
                        "Bole Brass apartment residence [Illustrative floor]",
                        "apartment_bole_brass.jpg", DocumentType.TITLE_DEED, "bole-brass-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Gotera 3-Bedroom Modern Apartment",
                        "Well-proportioned 168 sqm 3-bedroom, 3-bathroom apartment near Gotera junction with bright dining area and modern kitchen cabinetry. Public listing source: ethioproperty.com (2026-12-20).",
                        PropertyType.APARTMENT, ListingType.FOR_SALE, new BigDecimal("16044000.00"),
                        3, 3, new BigDecimal("168.00"), null, new BigDecimal("168.00"),
                        "Addis Ababa", "Addis Ababa", "Kirkos", "Gotera",
                        "Gotera transit corridor residence [Illustrative unit]",
                        "apartment_gotera_modern.png", DocumentType.TITLE_DEED, "gotera-apt-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Ayat Meri 1-Bedroom Residential Apartment",
                        "100 sqm 1-bedroom apartment along the Meri / Ayat corridor with open salon, balcony, and 1 bathroom (bathroom count illustrative). Public listing source: ethiopiapropertycentre.com (2026-12-20).",
                        PropertyType.APARTMENT, ListingType.FOR_SALE, new BigDecimal("8829700.00"),
                        1, 1, new BigDecimal("100.00"), null, new BigDecimal("100.00"),
                        "Addis Ababa", "Addis Ababa", "Lemi Kura", "Ayat Meri",
                        "Ayat Meri residential development [Illustrative block]",
                        "apartment_ayat_meri.jpg", DocumentType.TITLE_DEED, "ayat-meri-deed.pdf", TargetOutcome.PENDING_REVIEW
                ),
                new PropertySeedSpec(
                        "Summit 3-Bedroom New Residential Apartment",
                        "Newly built 3-bedroom residential apartment in Summit (98-128 sqm typology represented at 120 sqm, 2 bathrooms illustrative). Draft prepared prior to submission. Source: ethiopiapropertycentre.com (2026-12-20).",
                        PropertyType.APARTMENT, ListingType.FOR_SALE, new BigDecimal("12000000.00"),
                        3, 2, new BigDecimal("120.00"), null, new BigDecimal("120.00"),
                        "Addis Ababa", "Addis Ababa", "Lemi Kura", "Summit",
                        "Summit Condominium & Real Estate Zone [Illustrative unit]",
                        "apartment_summit_new.jpg", DocumentType.TITLE_DEED, "summit-apt-deed.pdf", TargetOutcome.DRAFT
                ),

                // 3 Townhouses (1 Approved/Published, 1 Pending, 1 Draft)
                new PropertySeedSpec(
                        "CMC Convention Center G+2 Townhouse",
                        "Multi-level G+2 Townhouse near CMC Convention Center on a 212 sqm plot with 144 sqm footprint, 7 bedrooms, wide terrace, and 3-car parking (bathroom count illustrative). Source: ethiopiapropertycentre.com (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("63999000.00"),
                        7, 4, new BigDecimal("144.00"), new BigDecimal("212.00"), new BigDecimal("144.00"),
                        "Addis Ababa", "Addis Ababa", "Yeka", "CMC",
                        "CMC Convention Center Townhouse Row [Illustrative block]",
                        "townhouse_cmc_convention.jpg", DocumentType.TITLE_DEED, "cmc-townhouse-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Summit G+1 3-Bedroom Townhouse",
                        "G+1 residential Townhouse in Summit within 150-165 sqm class featuring 3 bedrooms, 3 bathrooms, maid room, store, and private car parking (mid-range 18.5M ETB). Source: ethiopiapropertycentre.com (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("18500000.00"),
                        3, 3, new BigDecimal("160.00"), new BigDecimal("160.00"), new BigDecimal("145.00"),
                        "Addis Ababa", "Addis Ababa", "Lemi Kura", "Summit",
                        "Summit Townhouse Gated Compound [Illustrative street]",
                        "townhouse_summit_compound.jpg", DocumentType.TITLE_DEED, "summit-townhouse-deed.pdf", TargetOutcome.PENDING_REVIEW
                ),
                new PropertySeedSpec(
                        "Saris Haile Garment Corridor G+3 Townhouse",
                        "G+3 Townhouse in the Saris / Haile Garment corridor featuring a 72 sqm footprint, 5 bedrooms, 4 bathrooms, and covered parking bay. Draft awaiting final deed scan. Source: ethiopiapropertycentre.com (2026-12-20).",
                        PropertyType.HOUSE, ListingType.FOR_SALE, new BigDecimal("20000000.00"),
                        5, 4, new BigDecimal("72.00"), new BigDecimal("72.00"), new BigDecimal("195.00"),
                        "Addis Ababa", "Addis Ababa", "Nifas Silk-Lafto", "Saris",
                        "Saris - Haile Garment Townhouse Street [Illustrative address]",
                        "townhouse_saris_corridor.jpg", DocumentType.TITLE_DEED, "saris-townhouse-deed.pdf", TargetOutcome.DRAFT
                ),

                // 3 Residential Land Listings (1 Approved/Published, 1 Pending, 1 Draft)
                new PropertySeedSpec(
                        "Summit Goro Road 450 sqm Residential Plot",
                        "Cleared 450 sqm residential and mixed-development land plot located directly on Summit Goro Road with municipal infrastructure frontage. Public listing source: realethio.com (2026-12-20).",
                        PropertyType.LAND, ListingType.FOR_SALE, new BigDecimal("30000000.00"),
                        null, null, new BigDecimal("450.00"), new BigDecimal("450.00"), null,
                        "Addis Ababa", "Addis Ababa", "Lemi Kura", "Summit",
                        "Summit Goro Main Asphalt Frontage [Illustrative parcel]",
                        "land_summit_goro.jpg", DocumentType.SITE_PLAN, "summit-goro-siteplan.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Ayat Zone 250 sqm Residential Land Plot",
                        "250 sqm serviced residential land plot inside the Ayat expansion zone suitable for G+1 or G+2 family residence (priced within 13.5M-23M ETB market benchmark). Source: real.et (2026-12-20).",
                        PropertyType.LAND, ListingType.FOR_SALE, new BigDecimal("16500000.00"),
                        null, null, new BigDecimal("250.00"), new BigDecimal("250.00"), null,
                        "Addis Ababa", "Addis Ababa", "Lemi Kura", "Ayat",
                        "Ayat Residential Expansion Parcel [Illustrative plot]",
                        "land_ayat_plot.jpg", DocumentType.SITE_PLAN, "ayat-plot-siteplan.pdf", TargetOutcome.PENDING_REVIEW
                ),
                new PropertySeedSpec(
                        "Adama East 500 sqm Residential Foundation Plot",
                        "Graded 500 sqm residential land and foundation plot in Adama positioned within the 3.4M-6.8M ETB market band. Saved as seller draft prior to submission. Source: jiji.com.et (2026-12-20).",
                        PropertyType.LAND, ListingType.FOR_SALE, new BigDecimal("5200000.00"),
                        null, null, new BigDecimal("500.00"), new BigDecimal("500.00"), null,
                        "Oromia", "Adama", "Adama East", "Adama East",
                        "Adama East residential subdivision [Illustrative parcel]",
                        "land_adama_plot.jpg", DocumentType.SITE_PLAN, "adama-plot-siteplan.pdf", TargetOutcome.DRAFT
                ),

                // 2 Commercial Properties (1 Approved/Published, 1 Rejected)
                new PropertySeedSpec(
                        "Bole Michael G+7 Commercial Foundation and Retail",
                        "248 sqm main-road commercial plot in Bole Michael featuring pre-constructed G+7 structural foundation and active ground-floor retail shop rooms with restrooms. Source: realethio.com (2026-12-20).",
                        PropertyType.COMMERCIAL, ListingType.FOR_SALE, new BigDecimal("55000000.00"),
                        null, 2, new BigDecimal("248.00"), new BigDecimal("248.00"), new BigDecimal("210.00"),
                        "Addis Ababa", "Addis Ababa", "Bole", "Bole Michael",
                        "Bole Michael Commercial Corridor [Illustrative parcel]",
                        "commercial_bole_building.jpg", DocumentType.BUILDING_PERMIT, "bole-commercial-permit.pdf", TargetOutcome.APPROVED_PUBLISHED
                ),
                new PropertySeedSpec(
                        "Hawassa Central Mixed-Use Commercial Compound",
                        "397 sqm central commercial and multi-purpose compound in Hawassa positioned for hospitality, retail, or corporate office redevelopment. Public listing source: realethio.com (2026-12-20).",
                        PropertyType.COMMERCIAL, ListingType.FOR_SALE, new BigDecimal("28000000.00"),
                        null, 2, new BigDecimal("397.00"), new BigDecimal("397.00"), new BigDecimal("260.00"),
                        "Sidama", "Hawassa", "Hawassa Central", "Central Hawassa",
                        "Central Hawassa commercial avenue [Illustrative block]",
                        "commercial_hawassa_building.png", DocumentType.TITLE_DEED, "hawassa-commercial-deed.pdf", TargetOutcome.REJECTED
                ),

                // 1 Bole 24 Sale Apartment (Approved/Published -> total 10 Approved/Published, 4 Pending, 3 Draft, 1 Rejected)
                new PropertySeedSpec(
                        "Bole 24 Serviced 3-Bedroom Apartment for Sale",
                        "Furnished and serviced 3-bedroom apartment for sale in Bole 24 with 24/7 security, backup power, and modern interior finishing (area 140 sqm illustrative; asking sale price in ETB). Source: ethiopiapropertycentre.com / real.et (2026-12-20).",
                        PropertyType.APARTMENT, ListingType.FOR_SALE, new BigDecimal("18500000.00"),
                        3, 2, new BigDecimal("140.00"), null, new BigDecimal("140.00"),
                        "Addis Ababa", "Addis Ababa", "Bole", "Bole 24",
                        "Bole 24 diplomatic residential street [Illustrative building]",
                        "rental_bole24_apartment.png", DocumentType.TITLE_DEED, "bole24-sale-deed.pdf", TargetOutcome.APPROVED_PUBLISHED
                )
        );
    }

    public record PropertySeedSpec(
            String title,
            String description,
            PropertyType propertyType,
            ListingType listingType,
            BigDecimal price,
            Integer bedrooms,
            Integer bathrooms,
            BigDecimal areaSize,
            BigDecimal landSize,
            BigDecimal buildingSize,
            String region,
            String city,
            String subCity,
            String neighborhood,
            String addressDetails,
            String imageFilename,
            DocumentType documentType,
            String documentFilename,
            TargetOutcome targetOutcome
    ) {
        public PropertyRequest toRequest() {
            return new PropertyRequest(
                    title,
                    description,
                    propertyType,
                    listingType,
                    price,
                    "ETB",
                    bedrooms,
                    bathrooms,
                    areaSize,
                    "sqm",
                    landSize,
                    buildingSize,
                    "Ethiopia",
                    region,
                    city,
                    subCity,
                    neighborhood,
                    addressDetails,
                    null,
                    null,
                    null
            );
        }
    }

    private static final class InMemoryMultipartFile implements MultipartFile {

        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] bytes;

        private InMemoryMultipartFile(String name, String originalFilename, String contentType, byte[] bytes) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.bytes = bytes;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public String getOriginalFilename() {
            return originalFilename;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public boolean isEmpty() {
            return bytes.length == 0;
        }

        @Override
        public long getSize() {
            return bytes.length;
        }

        @Override
        public byte[] getBytes() {
            return bytes.clone();
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void transferTo(Path dest) throws IOException {
            Files.write(dest, bytes);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException {
            Files.write(dest.toPath(), bytes);
        }
    }
}
