package com.realestate.service.payment;

import java.math.BigDecimal;

/**
 * Payment provider abstraction allowing a sandbox test adapter during university development
 * and swapping in a certified payment gateway once approved without changing subscription logic.
 */
public interface PaymentGateway {

    String providerCode();

    record InitiationResult(String providerTransactionId, String checkoutInstructions) {
    }

    InitiationResult initiate(String transactionReference, BigDecimal amount, String currency, String sellerReference);

    String signPayload(String rawPayload);

    boolean verifyWebhookSignature(String rawPayload, String signatureHeader);
}
