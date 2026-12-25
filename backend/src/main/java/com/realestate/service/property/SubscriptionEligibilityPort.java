package com.realestate.service.property;

import java.util.UUID;

/**
 * Integration boundary evaluated before publishing a property listing.
 * Phase 2 supplies a default policy checking account/seller/property/inspection prerequisites;
 * Phase 3 (Member 3) replaces/enhances this bean with subscription-plan capacity & grace-period enforcement.
 */
public interface SubscriptionEligibilityPort {

    record EligibilityResult(boolean eligible, String reason) {
        public static EligibilityResult allow() {
            return new EligibilityResult(true, null);
        }

        public static EligibilityResult deny(String reason) {
            return new EligibilityResult(false, reason);
        }
    }

    EligibilityResult checkPublishEligibility(UUID sellerProfileId, int currentPublishedCount);
}
