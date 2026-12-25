package com.realestate.service.seller;

import com.realestate.config.AppProperties;
import com.realestate.exception.AppException;
import com.realestate.service.seller.FileUploadValidator.ValidatedUpload;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class PrivateFileStorageService implements FileStorageService {

    private final Path rootDir;

    public PrivateFileStorageService(AppProperties properties) {
        this.rootDir = Path.of(properties.getStorage().getPrivateDir()).toAbsolutePath().normalize();
    }

    @Override
    public StoredFile storeSellerDocument(UUID sellerId, MultipartFile file) {
        return storeValidatedFile("seller-docs/" + sellerId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storePropertyDocument(UUID propertyId, MultipartFile file) {
        return storeValidatedFile("property-docs/" + propertyId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storePropertyImage(UUID propertyId, MultipartFile file) {
        return storeValidatedFile("property-images/" + propertyId, file, FileUploadValidator.IMAGE_EXTENSIONS);
    }

    @Override
    public StoredFile storeInspectionEvidence(UUID inspectionId, MultipartFile file) {
        return storeValidatedFile("inspection-evidence/" + inspectionId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storePaymentReceipt(UUID paymentId, MultipartFile file) {
        return storeValidatedFile("payment-receipts/" + paymentId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public StoredFile storeLandAdminAttachment(UUID verificationId, MultipartFile file) {
        return storeValidatedFile("land-admin-docs/" + verificationId, file, FileUploadValidator.DOCUMENT_EXTENSIONS);
    }

    @Override
    public void deleteIfExists(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolveSafe(storageKey));
        } catch (IOException ignored) {
        }
    }

    private StoredFile storeValidatedFile(String folderPrefix, MultipartFile file, Set<String> allowedExtensions) {
        ValidatedUpload validated = FileUploadValidator.validate(folderPrefix, file, allowedExtensions);
        Path target = resolveSafe(validated.key());
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return new StoredFile(
                    validated.key(),
                    validated.sanitizedFilename(),
                    validated.detectedContentType(),
                    validated.fileSizeBytes()
            );
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded file", ex);
        }
    }

    @Override
    public Resource loadAsResource(String privateFileKey) {
        Path filePath = resolveSafe(privateFileKey);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw AppException.notFound("Verification document file not found in storage");
        }
        try {
            return new UrlResource(filePath.toUri());
        } catch (MalformedURLException ex) {
            throw AppException.notFound("Invalid storage file location");
        }
    }

    private Path resolveSafe(String key) {
        Path resolved = rootDir.resolve(key).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw AppException.badRequest("Invalid file storage path");
        }
        return resolved;
    }
}
