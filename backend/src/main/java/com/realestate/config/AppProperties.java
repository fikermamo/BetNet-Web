package com.realestate.config;

import com.realestate.domain.enums.DocumentType;
import com.realestate.domain.enums.SellerType;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String brandName = "Bet Net";
    private String baseUrl = "http://localhost:8080";
    private String defaultCurrency = "ETB";
    private final Storage storage = new Storage();
    private final Persistence persistence = new Persistence();
    private final Firebase firebase = new Firebase();
    private final Cors cors = new Cors();
    private final LandAdmin landAdmin = new LandAdmin();
    private final Payments payments = new Payments();
    private final SellerVerification sellerVerification = new SellerVerification();
    private final DemoSeed demoSeed = new DemoSeed();

    public String getBrandName() {
        return brandName;
    }

    public void setBrandName(String brandName) {
        this.brandName = brandName;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getDefaultCurrency() {
        return defaultCurrency;
    }

    public void setDefaultCurrency(String defaultCurrency) {
        this.defaultCurrency = defaultCurrency;
    }

    public Storage getStorage() {
        return storage;
    }

    public Persistence getPersistence() {
        return persistence;
    }

    public Firebase getFirebase() {
        return firebase;
    }

    public Cors getCors() {
        return cors;
    }

    public LandAdmin getLandAdmin() {
        return landAdmin;
    }

    public Payments getPayments() {
        return payments;
    }

    public SellerVerification getSellerVerification() {
        return sellerVerification;
    }

    public DemoSeed getDemoSeed() {
        return demoSeed;
    }

    public static class Storage {
        private String provider = "local";
        private String privateDir = "./storage/private";

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getPrivateDir() {
            return privateDir;
        }

        public void setPrivateDir(String privateDir) {
            this.privateDir = privateDir;
        }
    }

    public static class Persistence {
        private String provider = "jdbc";

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }
    }

    public static class Firebase {
        private String projectId = "";
        private String storageBucket = "";
        private String credentialsPath = "";
        private String credentialsJson = "";

        public String getProjectId() {
            return projectId;
        }

        public void setProjectId(String projectId) {
            this.projectId = projectId;
        }

        public String getStorageBucket() {
            return storageBucket;
        }

        public void setStorageBucket(String storageBucket) {
            this.storageBucket = storageBucket;
        }

        public String getCredentialsPath() {
            return credentialsPath;
        }

        public void setCredentialsPath(String credentialsPath) {
            this.credentialsPath = credentialsPath;
        }

        public String getCredentialsJson() {
            return credentialsJson;
        }

        public void setCredentialsJson(String credentialsJson) {
            this.credentialsJson = credentialsJson;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173", "http://127.0.0.1:5173");

        public List<String> getAllowedOrigins() {
            return allowedOrigins;
        }

        public void setAllowedOrigins(List<String> allowedOrigins) {
            this.allowedOrigins = allowedOrigins;
        }
    }

    public static class LandAdmin {
        private String inboundWebhookSecret = "";

        public String getInboundWebhookSecret() {
            return inboundWebhookSecret;
        }

        public void setInboundWebhookSecret(String inboundWebhookSecret) {
            this.inboundWebhookSecret = inboundWebhookSecret;
        }
    }

    public static class Payments {
        private String provider = "BANK_TRANSFER";
        private String webhookSecret = "disabled-manual-bank-transfer-only";
        private boolean allowSandboxVerification = false;

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }

        public boolean isAllowSandboxVerification() {
            return allowSandboxVerification;
        }

        public void setAllowSandboxVerification(boolean allowSandboxVerification) {
            this.allowSandboxVerification = allowSandboxVerification;
        }
    }

    public static class SellerVerification {
        private boolean allowDevVerificationPreview = true;
        private Map<SellerType, List<DocumentType>> requiredDocuments = defaultRules();

        public boolean isAllowDevVerificationPreview() {
            return allowDevVerificationPreview;
        }

        public void setAllowDevVerificationPreview(boolean allowDevVerificationPreview) {
            this.allowDevVerificationPreview = allowDevVerificationPreview;
        }

        public Map<SellerType, List<DocumentType>> getRequiredDocuments() {
            return requiredDocuments;
        }

        public void setRequiredDocuments(Map<SellerType, List<DocumentType>> requiredDocuments) {
            this.requiredDocuments = requiredDocuments;
        }

        private static Map<SellerType, List<DocumentType>> defaultRules() {
            Map<SellerType, List<DocumentType>> rules = new EnumMap<>(SellerType.class);
            rules.put(SellerType.OWNER, List.of(DocumentType.NATIONAL_ID));
            rules.put(SellerType.AUTHORIZED_REPRESENTATIVE, List.of(DocumentType.NATIONAL_ID, DocumentType.AUTHORIZATION_LETTER));
            rules.put(SellerType.AGENT, List.of(DocumentType.NATIONAL_ID, DocumentType.AGENT_LICENSE));
            rules.put(SellerType.COMPANY, List.of(DocumentType.NATIONAL_ID, DocumentType.BUSINESS_REGISTRATION));
            return rules;
        }
    }

    public static class DemoSeed {
        private boolean enabled = false;
        private String sellerEmail = "seller12@gmail.com";
        private String sellerPassword = "";
        private String sellerDisplayName = "Bet Net Demo Seller";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getSellerEmail() {
            return sellerEmail;
        }

        public void setSellerEmail(String sellerEmail) {
            this.sellerEmail = sellerEmail;
        }

        public String getSellerPassword() {
            return sellerPassword;
        }

        public void setSellerPassword(String sellerPassword) {
            this.sellerPassword = sellerPassword;
        }

        public String getSellerDisplayName() {
            return sellerDisplayName;
        }

        public void setSellerDisplayName(String sellerDisplayName) {
            this.sellerDisplayName = sellerDisplayName;
        }
    }
}
