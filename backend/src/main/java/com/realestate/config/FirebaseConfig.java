package com.realestate.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.storage.Bucket;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import com.google.firebase.cloud.StorageClient;
import org.springframework.boot.autoconfigure.condition.AnyNestedCondition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Initializes the Firebase Admin SDK (Firestore + Cloud Storage) using environment-supplied
 * credentials or Application Default Credentials on Google Cloud Run.
 */
@Configuration
@Conditional(FirebaseConfig.FirebaseEnabledCondition.class)
public class FirebaseConfig {

    static class FirebaseEnabledCondition extends AnyNestedCondition {
        FirebaseEnabledCondition() {
            super(ConfigurationPhase.REGISTER_BEAN);
        }

        @ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
        static class FirestoreEnabled {
        }

        @ConditionalOnProperty(name = "app.storage.provider", havingValue = "firebase")
        static class StorageEnabled {
        }
    }

    @Bean
    public FirebaseApp firebaseApp(AppProperties properties) throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }
        AppProperties.Firebase fb = properties.getFirebase();
        GoogleCredentials credentials = resolveCredentials(fb);

        FirebaseOptions.Builder builder = FirebaseOptions.builder()
                .setCredentials(credentials);
        if (fb.getProjectId() != null && !fb.getProjectId().isBlank()) {
            builder.setProjectId(fb.getProjectId().trim());
        }
        if (fb.getStorageBucket() != null && !fb.getStorageBucket().isBlank()) {
            builder.setStorageBucket(fb.getStorageBucket().trim());
        }
        return FirebaseApp.initializeApp(builder.build());
    }

    @Bean
    @ConditionalOnProperty(name = "app.persistence.provider", havingValue = "firestore")
    public Firestore firestore(FirebaseApp firebaseApp) {
        return FirestoreClient.getFirestore(firebaseApp);
    }

    @Bean
    @ConditionalOnProperty(name = "app.storage.provider", havingValue = "firebase")
    public Bucket firebaseStorageBucket(FirebaseApp firebaseApp, AppProperties properties) {
        String bucketName = properties.getFirebase().getStorageBucket();
        if (bucketName == null || bucketName.isBlank()) {
            return StorageClient.getInstance(firebaseApp).bucket();
        }
        return StorageClient.getInstance(firebaseApp).bucket(bucketName.trim());
    }

    private GoogleCredentials resolveCredentials(AppProperties.Firebase fb) throws IOException {
        if (fb.getCredentialsJson() != null && !fb.getCredentialsJson().isBlank()) {
            try (InputStream in = new ByteArrayInputStream(fb.getCredentialsJson().getBytes(StandardCharsets.UTF_8))) {
                return GoogleCredentials.fromStream(in);
            }
        }
        if (fb.getCredentialsPath() != null && !fb.getCredentialsPath().isBlank()) {
            try (InputStream in = new FileInputStream(fb.getCredentialsPath().trim())) {
                return GoogleCredentials.fromStream(in);
            }
        }
        return GoogleCredentials.getApplicationDefault();
    }
}
