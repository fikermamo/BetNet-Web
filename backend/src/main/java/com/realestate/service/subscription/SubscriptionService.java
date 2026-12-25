package com.realestate.service.subscription;

import com.realestate.config.AppProperties;
import com.realestate.domain.entity.SellerProfile;
import com.realestate.domain.entity.Subscription;
import com.realestate.domain.entity.SubscriptionPlan;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.domain.enums.NotificationType;
import com.realestate.domain.enums.SubscriptionStatus;
import com.realestate.exception.AppException;
import com.realestate.presentation.dto.PagedResponse;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.CreateOrUpdatePlanRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.CreateSubscriptionRequest;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.PlanView;
import com.realestate.presentation.dto.SubscriptionAndPaymentDtos.SubscriptionView;
import com.realestate.repository.property.PropertyRepository;
import com.realestate.repository.seller.SellerProfileRepository;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import com.realestate.repository.subscription.SubscriptionRepository;
import com.realestate.repository.subscription.SubscriptionRepository.SubscriptionDetailRow;
import com.realestate.service.administration.AuditService;
import com.realestate.service.engagement.NotificationService;
import com.realestate.service.property.SubscriptionEligibilityPort;
import org.springframework.context.annotation.Primary;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@Primary
public class SubscriptionService implements SubscriptionEligibilityPort {

    public static final Duration GRACE_PERIOD_DURATION = Duration.ofDays(7);

    private final SubscriptionPlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final PropertyRepository propertyRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    public SubscriptionService(SubscriptionPlanRepository planRepository,
                               SubscriptionRepository subscriptionRepository,
                               SellerProfileRepository sellerProfileRepository,
                               PropertyRepository propertyRepository,
                               AuditService auditService,
                               NotificationService notificationService,
                               AppProperties appProperties,
                               ObjectMapper objectMapper) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.propertyRepository = propertyRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
    }

    public List<PlanView> listActivePlans() {
        return planRepository.findAllActive().stream().map(this::toPlanView).toList();
    }

    public List<PlanView> listAllPlansForAdmin() {
        return planRepository.findAll().stream().map(this::toPlanView).toList();
    }

    @Transactional
    public PlanView createPlan(UUID adminId, CreateOrUpdatePlanRequest request) {
        Instant now = Instant.now();
        UUID planId = UUID.randomUUID();
        String currency = (request.currency() == null || request.currency().isBlank())
                ? appProperties.getDefaultCurrency().toUpperCase(Locale.ROOT)
                : request.currency().trim().toUpperCase(Locale.ROOT);
        String featuresJson = objectMapper.writeValueAsString(
                request.features() == null ? List.of() : request.features());

        SubscriptionPlan plan = new SubscriptionPlan(
                planId,
                request.name().trim(),
                request.description() == null ? null : request.description().trim(),
                request.price(),
                currency,
                request.billingInterval(),
                request.maxActiveListings(),
                featuresJson,
                request.active(),
                now,
                now
        );
        planRepository.insert(plan);
        auditService.record(adminId, "SUBSCRIPTION_PLAN_CREATED", "SUBSCRIPTION_PLAN", planId,
                Map.of("name", plan.name(), "maxActiveListings", plan.maxActiveListings()));
        return toPlanView(plan);
    }

    @Transactional
    public PlanView updatePlan(UUID adminId, UUID planId, CreateOrUpdatePlanRequest request) {
        SubscriptionPlan existing = planRepository.findById(planId)
                .orElseThrow(() -> AppException.notFound("Subscription plan not found"));
        String currency = (request.currency() == null || request.currency().isBlank())
                ? existing.currency()
                : request.currency().trim().toUpperCase(Locale.ROOT);
        String featuresJson = request.features() == null
                ? existing.featuresJson()
                : objectMapper.writeValueAsString(request.features());

        SubscriptionPlan updated = new SubscriptionPlan(
                existing.id(),
                request.name().trim(),
                request.description() == null ? null : request.description().trim(),
                request.price(),
                currency,
                request.billingInterval(),
                request.maxActiveListings(),
                featuresJson,
                request.active(),
                existing.createdAt(),
                Instant.now()
        );
        planRepository.update(updated);
        auditService.record(adminId, "SUBSCRIPTION_PLAN_UPDATED", "SUBSCRIPTION_PLAN", planId,
                Map.of("name", updated.name(), "active", updated.active()));
        return toPlanView(updated);
    }

    @Transactional
    public SubscriptionView getCurrentSubscription(UUID userId) {
        SellerProfile seller = requireSeller(userId);
        processSellerExpiryTransitions(seller.id(), Instant.now());
        Optional<SubscriptionDetailRow> current = subscriptionRepository.findCurrentEffectiveBySellerId(seller.id());
        if (current.isPresent()) {
            return toSubscriptionView(current.get());
        }
        return planRepository.findDefaultFreePlan()
                .map(freePlan -> activateFreePlanForSeller(seller.id(), freePlan, Instant.now()))
                .orElse(null);
    }

    public PagedResponse<SubscriptionView> getMyHistory(UUID userId, int page, int size) {
        SellerProfile seller = requireSeller(userId);
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        List<SubscriptionView> items = subscriptionRepository.findHistoryBySellerId(seller.id(), safePage, safeSize)
                .stream()
                .map(this::toSubscriptionView)
                .toList();
        long total = subscriptionRepository.countBySellerId(seller.id());
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    public PagedResponse<SubscriptionView> listAllForAdmin(SubscriptionStatus status, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        List<SubscriptionView> items = subscriptionRepository.findAllForAdmin(status, safePage, safeSize)
                .stream()
                .map(this::toSubscriptionView)
                .toList();
        long total = subscriptionRepository.countAllForAdmin(status);
        return PagedResponse.of(items, safePage, safeSize, total);
    }

    /**
     * Creates a free active subscription immediately when price == 0, or creates a PENDING subscription
     * that remains inactive until verified payment confirmation activates it.
     */
    @Transactional
    public SubscriptionView createSubscription(UUID userId, CreateSubscriptionRequest request) {
        SellerProfile seller = requireSeller(userId);
        SubscriptionPlan plan = planRepository.findById(request.planId())
                .filter(SubscriptionPlan::active)
                .orElseThrow(() -> AppException.notFound("Active subscription plan not found"));

        Instant now = Instant.now();
        if (plan.price().compareTo(BigDecimal.ZERO) == 0 || plan.billingInterval() == BillingInterval.FREE) {
            return activateFreePlanForSeller(seller.id(), plan, now);
        }

        UUID subId = UUID.randomUUID();
        Subscription pending = new Subscription(
                subId,
                seller.id(),
                plan.id(),
                SubscriptionStatus.PENDING,
                null,
                null,
                null,
                false,
                now,
                now
        );
        subscriptionRepository.insert(pending);
        auditService.record(userId, "SUBSCRIPTION_REQUESTED", "SUBSCRIPTION", subId,
                Map.of("planId", plan.id().toString(), "status", "PENDING"));
        return toSubscriptionView(subscriptionRepository.findById(subId).orElseThrow());
    }

    @Transactional
    public SubscriptionView requestRenewal(UUID userId, UUID subscriptionId) {
        SellerProfile seller = requireSeller(userId);
        SubscriptionDetailRow row = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> AppException.notFound("Subscription not found"));
        if (!row.subscription().sellerId().equals(seller.id())) {
            throw AppException.forbidden("You do not own this subscription");
        }
        return createSubscription(userId, new CreateSubscriptionRequest(
                row.subscription().planId(),
                false
        ));
    }

    @Transactional
    public SubscriptionView cancelSubscription(UUID userId, UUID subscriptionId) {
        SellerProfile seller = requireSeller(userId);
        SubscriptionDetailRow row = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> AppException.notFound("Subscription not found"));
        if (!row.subscription().sellerId().equals(seller.id())) {
            throw AppException.forbidden("You do not own this subscription");
        }
        Subscription sub = row.subscription();
        Instant now = Instant.now();
        subscriptionRepository.updateState(
                sub.id(),
                SubscriptionStatus.CANCELLED,
                sub.startDate(),
                sub.endDate(),
                sub.gracePeriodEnd(),
                false,
                now
        );
        auditService.record(userId, "SUBSCRIPTION_CANCELLED", "SUBSCRIPTION", sub.id(), Map.of());
        return toSubscriptionView(subscriptionRepository.findById(sub.id()).orElseThrow());
    }

    /**
     * Activates a paid subscription strictly from trusted payment verification.
     */
    @Transactional
    public SubscriptionDetailRow activateOrExtendPaidSubscription(UUID sellerId,
                                                                  UUID subscriptionId,
                                                                  Instant activationTime) {
        SubscriptionDetailRow row = subscriptionRepository.findById(subscriptionId)
                .orElseThrow(() -> AppException.notFound("Subscription record for payment not found"));
        if (!row.subscription().sellerId().equals(sellerId)) {
            throw AppException.badRequest("Payment seller does not match subscription owner");
        }

        SubscriptionPlan plan = planRepository.findById(row.subscription().planId())
                .orElseThrow(() -> AppException.notFound("Subscription plan not found"));

        Instant start = row.subscription().startDate() != null
                && row.subscription().endDate() != null
                && row.subscription().endDate().isAfter(activationTime)
                ? row.subscription().startDate()
                : activationTime;

        Instant baseEnd = row.subscription().endDate() != null
                && row.subscription().endDate().isAfter(activationTime)
                ? row.subscription().endDate()
                : activationTime;

        Instant newEnd = switch (plan.billingInterval()) {
            case MONTHLY -> baseEnd.plus(Duration.ofDays(30));
            case QUARTERLY -> baseEnd.plus(Duration.ofDays(90));
            case ANNUAL -> baseEnd.plus(Duration.ofDays(365));
            case FREE -> null;
        };
        Instant graceEnd = newEnd == null ? null : newEnd.plus(GRACE_PERIOD_DURATION);

        subscriptionRepository.closeActiveAndGraceExcept(
                sellerId, subscriptionId, SubscriptionStatus.EXPIRED, activationTime);
        subscriptionRepository.updateState(
                subscriptionId,
                SubscriptionStatus.ACTIVE,
                start,
                newEnd,
                graceEnd,
                row.subscription().autoRenew(),
                activationTime
        );

        SubscriptionDetailRow updated = subscriptionRepository.findById(subscriptionId).orElseThrow();
        notificationService.notifySafely(
                updated.ownerUserId(),
                NotificationType.SUBSCRIPTION_ACTIVATED,
                "Subscription plan active",
                "Your " + updated.planName() + " subscription is now active (up to "
                        + updated.maxActiveListings() + " active listings).",
                Map.of("subscriptionId", subscriptionId.toString(), "plan", updated.planName())
        );
        return updated;
    }

    @Override
    @Transactional
    public EligibilityResult checkPublishEligibility(UUID sellerProfileId, int currentPublishedCount) {
        Instant now = Instant.now();
        processSellerExpiryTransitions(sellerProfileId, now);

        Optional<SubscriptionDetailRow> currentOpt =
                subscriptionRepository.findCurrentEffectiveBySellerId(sellerProfileId);
        if (currentOpt.isEmpty()) {
            Optional<SubscriptionPlan> freePlan = planRepository.findDefaultFreePlan();
            if (freePlan.isEmpty()) {
                return EligibilityResult.deny("An active seller subscription plan is required to publish properties");
            }
            SubscriptionView freeView = activateFreePlanForSeller(sellerProfileId, freePlan.get(), now);
            if (currentPublishedCount >= freeView.maxActiveListings()) {
                return EligibilityResult.deny("Starter Free plan permits at most "
                        + freeView.maxActiveListings()
                        + " active published listing. Upgrade your subscription plan to publish more.");
            }
            return EligibilityResult.allow();
        }

        SubscriptionDetailRow current = currentOpt.get();
        SubscriptionStatus status = current.subscription().subscriptionStatus();
        if (status == SubscriptionStatus.GRACE_PERIOD) {
            return EligibilityResult.deny(
                    "Your subscription is in its 7-day grace period. Existing listings stay visible, but new publishing is blocked until renewal.");
        }
        if (status != SubscriptionStatus.ACTIVE) {
            return EligibilityResult.deny("Active subscription required before publishing properties");
        }
        if (currentPublishedCount >= current.maxActiveListings()) {
            return EligibilityResult.deny("Active plan '" + current.planName() + "' allows at most "
                    + current.maxActiveListings() + " published listings. Upgrade or unpublish another listing first.");
        }
        return EligibilityResult.allow();
    }

    @Scheduled(fixedDelay = 300_000)
    @Transactional
    public void processLifecycleTransitions() {
        processTransitionsInternal(null, Instant.now());
    }

    @Transactional
    public void processSellerExpiryTransitions(UUID sellerId, Instant now) {
        processTransitionsInternal(sellerId, now);
    }

    private void processTransitionsInternal(UUID filterSellerId, Instant now) {
        List<SubscriptionDetailRow> expiredActive = subscriptionRepository.findActivePastEndDate(now);
        for (SubscriptionDetailRow row : expiredActive) {
            Subscription sub = row.subscription();
            if (filterSellerId != null && !sub.sellerId().equals(filterSellerId)) {
                continue;
            }
            Instant graceEnd = sub.gracePeriodEnd() != null
                    ? sub.gracePeriodEnd()
                    : sub.endDate().plus(GRACE_PERIOD_DURATION);
            if (graceEnd.isBefore(now)) {
                expireSubscriptionAndHideOverflow(row, now);
            } else {
                subscriptionRepository.updateState(
                        sub.id(), SubscriptionStatus.GRACE_PERIOD, sub.startDate(), sub.endDate(),
                        graceEnd, sub.autoRenew(), now);
                notificationService.notifySafely(
                        row.ownerUserId(),
                        NotificationType.SUBSCRIPTION_EXPIRY_REMINDER,
                        "Subscription entered 7-day grace period",
                        "Renew your " + row.planName() + " plan before " + graceEnd
                                + " to retain publishing capacity.",
                        Map.of("subscriptionId", sub.id().toString())
                );
            }
        }

        List<SubscriptionDetailRow> pastGrace = subscriptionRepository.findGracePastEnd(now);
        for (SubscriptionDetailRow row : pastGrace) {
            if (filterSellerId != null && !row.subscription().sellerId().equals(filterSellerId)) {
                continue;
            }
            expireSubscriptionAndHideOverflow(row, now);
        }
    }

    private void expireSubscriptionAndHideOverflow(SubscriptionDetailRow row, Instant now) {
        Subscription sub = row.subscription();
        subscriptionRepository.updateState(
                sub.id(), SubscriptionStatus.EXPIRED, sub.startDate(), sub.endDate(),
                sub.gracePeriodEnd(), sub.autoRenew(), now);

        int freeKeepCount = planRepository.findDefaultFreePlan()
                .map(SubscriptionPlan::maxActiveListings)
                .orElse(0);
        int hidden = propertyRepository.hideExcessPublishedListings(sub.sellerId(), freeKeepCount, now);

        auditService.record(row.ownerUserId(), "SUBSCRIPTION_EXPIRED", "SUBSCRIPTION", sub.id(),
                Map.of("hiddenProperties", hidden));
        notificationService.notifySafely(
                row.ownerUserId(),
                NotificationType.SUBSCRIPTION_EXPIRY_REMINDER,
                "Subscription expired",
                hidden > 0
                        ? "Your subscription expired after the 7-day grace period and " + hidden
                        + " excess paid listing(s) were hidden. Renew to restore visibility."
                        : "Your subscription expired after the 7-day grace period.",
                Map.of("subscriptionId", sub.id().toString(), "hiddenProperties", hidden)
        );
    }

    private SubscriptionView activateFreePlanForSeller(UUID sellerId, SubscriptionPlan freePlan, Instant now) {
        UUID id = UUID.randomUUID();
        Subscription sub = new Subscription(
                id,
                sellerId,
                freePlan.id(),
                SubscriptionStatus.ACTIVE,
                now,
                null,
                null,
                false,
                now,
                now
        );
        subscriptionRepository.closeActiveAndGraceExcept(sellerId, id, SubscriptionStatus.EXPIRED, now);
        subscriptionRepository.insert(sub);
        return toSubscriptionView(subscriptionRepository.findById(id).orElseThrow());
    }

    private SellerProfile requireSeller(UUID userId) {
        return sellerProfileRepository.findByUserId(userId)
                .orElseThrow(() -> AppException.badRequest("Complete seller onboarding first"));
    }

    private PlanView toPlanView(SubscriptionPlan plan) {
        List<String> features = List.of();
        if (plan.featuresJson() != null && !plan.featuresJson().isBlank()) {
            try {
                features = objectMapper.readValue(plan.featuresJson(), new TypeReference<>() {});
            } catch (RuntimeException ignored) {
            }
        }
        return new PlanView(
                plan.id(),
                plan.name(),
                plan.description(),
                plan.price(),
                plan.currency(),
                plan.billingInterval(),
                plan.maxActiveListings(),
                features,
                plan.active()
        );
    }

    private SubscriptionView toSubscriptionView(SubscriptionDetailRow row) {
        Subscription sub = row.subscription();
        String sellerName = row.sellerDisplayName() != null && !row.sellerDisplayName().isBlank()
                ? row.sellerDisplayName()
                : row.ownerFullName();
        return new SubscriptionView(
                sub.id(),
                sub.sellerId(),
                row.ownerUserId(),
                sellerName,
                sub.planId(),
                row.planName(),
                row.planPrice(),
                row.planCurrency(),
                row.billingInterval(),
                row.maxActiveListings(),
                sub.subscriptionStatus(),
                sub.startDate(),
                sub.endDate(),
                sub.gracePeriodEnd(),
                sub.autoRenew(),
                sub.createdAt(),
                sub.updatedAt()
        );
    }
}
