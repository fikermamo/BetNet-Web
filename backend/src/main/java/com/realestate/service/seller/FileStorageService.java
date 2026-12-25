package com.realestate.service.seller;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * Abstraction for validated private & media file storage (local disk in dev/local,
 * Firebase Storage in firebase/production).
 */
public interface FileStorageService {

    record StoredFile(
            String privateFileKey,
            String sanitizedFilename,
            String detectedContentType,
            long fileSizeBytes
    ) {
    }

    StoredFile storeSellerDocument(UUID sellerId, MultipartFile file);

    StoredFile storePropertyDocument(UUID propertyId, MultipartFile file);

    StoredFile storePropertyImage(UUID propertyId, MultipartFile file);

    StoredFile storeInspectionEvidence(UUID inspectionId, MultipartFile file);

    StoredFile storePaymentReceipt(UUID paymentId, MultipartFile file);

    StoredFile storeLandAdminAttachment(UUID verificationId, MultipartFile file);

    void deleteIfExists(String storageKey);

    Resource loadAsResource(String privateFileKey);
}
