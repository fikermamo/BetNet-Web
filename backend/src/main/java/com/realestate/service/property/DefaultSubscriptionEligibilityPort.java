package com.realestate.service.property;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class DefaultSubscriptionEligibilityPort implements SubscriptionEligibilityPort {

    @Override
    public EligibilityResult checkPublishEligibility(UUID sellerProfileId, int currentPublishedCount) {
        return EligibilityResult.allow();
    }
}
