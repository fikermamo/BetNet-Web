package com.realestate.service.payment;

import com.realestate.config.AppProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

@Component
public class SandboxTestPaymentGateway implements PaymentGateway {

    public static final String PROVIDER_CODE = "SANDBOX_TEST";
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final AppProperties appProperties;

    public SandboxTestPaymentGateway(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public String providerCode() {
        return PROVIDER_CODE;
    }

    @Override
    public InitiationResult initiate(String transactionReference,
                                     BigDecimal amount,
                                     String currency,
                                     String sellerReference) {
        String providerTxId = "SBX-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        String note = "Sandbox test checkout prepared for reference " + transactionReference;
        return new InitiationResult(providerTxId, note);
    }

    @Override
    public String signPayload(String rawPayload) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec key = new SecretKeySpec(
                    appProperties.getPayments().getWebhookSecret().getBytes(StandardCharsets.UTF_8),
                    HMAC_SHA256
            );
            mac.init(key);
            byte[] digest = mac.doFinal(rawPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute payment webhook signature", ex);
        }
    }

    @Override
    public boolean verifyWebhookSignature(String rawPayload, String signatureHeader) {
        if (rawPayload == null || signatureHeader == null || signatureHeader.isBlank()) {
            return false;
        }
        String normalized = signatureHeader.trim();
        if (normalized.startsWith("sha256=")) {
            normalized = normalized.substring("sha256=".length());
        }
        String expected = signPayload(rawPayload);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                normalized.toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}
