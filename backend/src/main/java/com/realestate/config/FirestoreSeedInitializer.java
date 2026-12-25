package com.realestate.config;

import com.realestate.domain.entity.SubscriptionPlan;
import com.realestate.domain.enums.BillingInterval;
import com.realestate.repository.subscription.SubscriptionPlanRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Seeds the baseline Bet Net subscription plans into Firestore when no plans exist yet.
 * Preserves the exact plan IDs, prices, billing intervals, and listing limits from V5.
 */
@Component
@Order(1)
@ConditionalOnExpression("'${app.persistence.provider:firestore}' == 'firestore' || '${app.persistence.provider:firestore}' == 'inmemory'")
public class FirestoreSeedInitializer implements ApplicationRunner {

    private final SubscriptionPlanRepository planRepository;

    public FirestoreSeedInitializer(SubscriptionPlanRepository planRepository) {
        this.planRepository = planRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!planRepository.findAll().isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        List<SubscriptionPlan> defaults = List.of(
                new SubscriptionPlan(
                        UUID.fromString("30000000-0000-4000-8000-000000000001"),
                        "Starter Free",
                        "Entry plan for individual verified owners publishing a single property listing.",
                        new BigDecimal("0.00"),
                        "ETB",
                        BillingInterval.FREE,
                        1,
                        "[\"1 active published listing\", \"Verified seller badge\", \"Direct buyer inquiries\"]",
                        true,
                        now,
                        now
                ),
                new SubscriptionPlan(
                        UUID.fromString("30000000-0000-4000-8000-000000000002"),
                        "Growth Monthly",
                        "Expanded monthly capacity for active sellers and property representatives.",
                        new BigDecimal("1500.00"),
                        "ETB",
                        BillingInterval.MONTHLY,
                        10,
                        "[\"Up to 10 active published listings\", \"7-day post-expiry grace period\", \"Appointment scheduling workflow\"]",
                        true,
                        now,
                        now
                ),
                new SubscriptionPlan(
                        UUID.fromString("30000000-0000-4000-8000-000000000003"),
                        "Agency Annual",
                        "High-capacity annual plan designed for licensed brokerages and property developers.",
                        new BigDecimal("15000.00"),
                        "ETB",
                        BillingInterval.ANNUAL,
                        50,
                        "[\"Up to 50 active published listings\", \"7-day post-expiry grace period\", \"Priority portfolio overview\"]",
                        true,
                        now,
                        now
                )
        );
        for (SubscriptionPlan plan : defaults) {
            planRepository.insert(plan);
        }
    }
}
