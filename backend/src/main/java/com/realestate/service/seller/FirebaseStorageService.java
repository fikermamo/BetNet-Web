package com.realestate.service.seller;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.Bucket;
import com.realestate.exception.AppException;
import com.realestate.service.seller.FileUploadValidator.ValidatedUpload;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import java.util.UUID;

/**
 * Firebase Cloud Storage implementation of {@link FileStorageService}.
 * All objects remain private in the bucket and are served only through authorized backend endpoints.
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "firebase")
public class FirebaseStorageService implements FileStorageService {

    private final Bucket bucket;

    public FirebaseStorageService(Bucket bucket) {
        this.bucket = bucket;
    }

    @Override
    public StoredFile storeSellerDocument(UUID sellerId, MultipartFile file) {
        return storeValidated("seller-docs/" + sellerId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storePropertyDocument(UUID propertyId, MultipartFile file) {
        return storeValidated("property-docs/" + propertyId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storePropertyImage(UUID propertyId, MultipartFile file) {
        return storeValidated("property-images/" + propertyId, file, FileUploadValidator.IMAGE_EXTENSIONS);
    }

    @Override
    public StoredFile storeInspectionEvidence(UUID inspectionId, MultipartFile file) {
        return storeValidated("inspection-evidence/" + inspectionId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storePaymentReceipt(UUID paymentId, MultipartFile file) {
        return storeValidated("payment-receipts/" + paymentId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storeLandAdminAttachment(UUID verificationId, MultipartFile file) {
        return storeValidated("land-admin-docs/" + verificationId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public void deleteIfExists(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        Blob blob = bucket.get(normalizeKey(storageKey));
        if (blob != null) {
            blob.delete();
        }
    }

    @Override
    public Resource loadAsResource(String privateFileKey) {
        String key = normalizeKey(privateFileKey);
        Blob blob = bucket.get(key);
        if (blob == null || !blob.exists()) {
            throw AppException.notFound("File not found in Firebase Storage");
        }
        byte[] content = blob.getContent();
        return new ByteArrayResource(content);
    }

    private StoredFile storeValidated(String folderPrefix, MultipartFile file, Set<String> allowedExtensions) {
        ValidatedUpload validated = FileUploadValidator.validate(folderPrefix, file, allowedExtensions);
        try (InputStream in = file.getInputStream()) {
            bucket.create(validated.key(), in, validated.detectedContentType());
            return new StoredFile(
                    validated.key(),
                    validated.sanitizedFilename(),
                    validated.detectedContentType(),
                    validated.fileSizeBytes()
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to upload file to Firebase Storage", ex);
        }
    }

    private String normalizeKey(String key) {
        if (key == null || key.isBlank() || key.contains("..")) {
            throw AppException.badRequest("Invalid file storage path");
        }
        return key.startsWith("/") ? key.substring(1) : key;
    }
}
