package com.realestate.service.seller;

import com.realestate.exception.AppException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Shared file upload validation (10 MB cap, extension allowlist, magic-byte inspection)
 * used by both local and Firebase Storage implementations.
 */
final class FileUploadValidator {

    static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
    static final Set<String> DOCUMENT_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg");
    static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp");

    record ValidatedUpload(
            String key,
            String sanitizedFilename,
            String detectedContentType,
            long fileSizeBytes
    ) {
    }

    private FileUploadValidator() {
    }

    static ValidatedUpload validate(String folderPrefix, MultipartFile file, Set<String> allowedExtensions) {
        if (file == null || file.isEmpty()) {
            throw AppException.badRequest("File upload is required", "file");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw AppException.badRequest("File size exceeds 10 MB limit", "file");
        }

        String rawName = file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename();
        int slash = Math.max(rawName.lastIndexOf('/'), rawName.lastIndexOf('\\'));
        String baseName = slash >= 0 ? rawName.substring(slash + 1) : rawName;
        String originalName = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String ext = extractExtension(originalName);
        if (!allowedExtensions.contains(ext)) {
            String message = allowedExtensions.contains("pdf")
                    ? "Only PDF, PNG, and JPG/JPEG files are supported"
                    : "Only PNG, JPG/JPEG, and WebP image files are supported";
            throw AppException.badRequest(message, "file");
        }

        String detectedContentType = inspectMagicHeader(file, ext);
        String key = folderPrefix + "/" + UUID.randomUUID() + "." + ext;
        return new ValidatedUpload(key, originalName, detectedContentType, file.getSize());
    }

    private static String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String inspectMagicHeader(MultipartFile file, String ext) {
        byte[] header = new byte[12];
        int read;
        try (InputStream in = file.getInputStream()) {
            read = in.read(header);
        } catch (IOException ex) {
            throw AppException.badRequest("Unable to read uploaded file", "file");
        }

        if ("pdf".equals(ext) && read >= 5
                && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F' && header[4] == '-') {
            return "application/pdf";
        }
        if ("png".equals(ext) && read >= 4
                && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G') {
            return "image/png";
        }
        if (("jpg".equals(ext) || "jpeg".equals(ext)) && read >= 3
                && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if ("webp".equals(ext) && read >= 12
                && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "image/webp";
        }
        throw AppException.badRequest("Uploaded file content does not match its declared PDF/PNG/JPEG/WebP format", "file");
    }
}
