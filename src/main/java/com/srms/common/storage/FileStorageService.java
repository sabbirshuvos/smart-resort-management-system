package com.srms.common.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.srms.common.exception.BusinessRuleException;
import com.srms.config.AppProperties;

/**
 * Saves uploaded images under the configured upload folder.
 * The file type is decided from the file's first bytes, never from the name the user sent,
 * and files are stored under a random name, so uploads cannot overwrite each other or escape the folder.
 */
@Service
public class FileStorageService {

    public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final Path root;

    public FileStorageService(AppProperties appProperties) {
        this.root = Paths.get(appProperties.storage().uploadDir()).toAbsolutePath().normalize();
    }

    /** @return the stored file name (not the full path) */
    public String storeImage(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Choose an image file to upload.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessRuleException("Each image must be 5 MB or smaller.");
        }
        try {
            byte[] header;
            try (InputStream in = file.getInputStream()) {
                header = in.readNBytes(12);
            }
            String extension = detectExtension(header);
            if (extension == null) {
                throw new BusinessRuleException("Only JPG, PNG or WebP images are allowed.");
            }
            Path directory = root.resolve(subFolder).normalize();
            Files.createDirectories(directory);
            String fileName = UUID.randomUUID() + "." + extension;
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, directory.resolve(fileName));
            }
            return fileName;
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not save the uploaded image.", ex);
        }
    }

    /** Removes a stored file. Problems are logged, not thrown, so a missing file never blocks an admin action. */
    public void deleteQuietly(String subFolder, String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return;
        }
        try {
            Path target = root.resolve(subFolder).resolve(fileName).normalize();
            if (target.startsWith(root)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ex) {
            log.warn("Could not delete file {}/{}: {}", subFolder, fileName, ex.getMessage());
        }
    }

    /** @return jpg, png or webp, or null when the bytes are not one of those image types */
    static String detectExtension(byte[] h) {
        if (h == null) {
            return null;
        }
        if (h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (h.length >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A) {
            return "png";
        }
        if (h.length >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
