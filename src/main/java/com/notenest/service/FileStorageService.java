package com.notenest.service;

import com.notenest.config.UploadProperties;
import com.notenest.exception.InvalidFileException;
import com.notenest.exception.ResourceNotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Handles secure file validation, SHA-256 duplicate fingerprinting,
 * UUID naming, and safe storage OUTSIDE the public static folder.
 */
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png", "webp");

    private final Path notesDir;
    private final long maxFileSizeBytes;

    public FileStorageService(UploadProperties uploadProperties) {
        this.notesDir = Paths.get(uploadProperties.getDir()).toAbsolutePath().normalize().resolve("notes");
        this.maxFileSizeBytes = uploadProperties.getMaxFileSizeBytes();
    }

    /**
     * Validates an uploaded file (non-empty, <= 10 MB, allowed extension + matching magic bytes)
     * and computes its SHA-256 hash BEFORE writing anything to disk.
     */
    public ValidatedFile validateAndHash(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Please choose a file to upload.");
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw new InvalidFileException("File exceeds the maximum allowed size of 10 MB.");
        }

        String sanitizedOriginal = sanitizeOriginalFilename(file.getOriginalFilename());
        String extension = extractExtension(sanitizedOriginal);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidFileException("Only PDF, JPG, JPEG, PNG, and WEBP files are allowed.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new InvalidFileException("Could not read the uploaded file. Please try again.");
        }

        if (bytes.length == 0) {
            throw new InvalidFileException("Uploaded file is empty.");
        }
        if (bytes.length > maxFileSizeBytes) {
            throw new InvalidFileException("File exceeds the maximum allowed size of 10 MB.");
        }

        String detectedMime = detectMimeTypeByMagicBytes(bytes, extension);
        String sha256Hash = computeSha256(bytes);

        return new ValidatedFile(sanitizedOriginal, extension, detectedMime, bytes.length, sha256Hash, bytes);
    }

    /**
     * Saves validated bytes under a random UUID filename inside ./uploads/notes/.
     */
    public StoredFile save(ValidatedFile validated) {
        try {
            Files.createDirectories(notesDir);
            String storedFilename = UUID.randomUUID() + "." + validated.extension();
            Path targetPath = notesDir.resolve(storedFilename).normalize();

            // Path traversal guard: never write outside notesDir
            if (!targetPath.startsWith(notesDir)) {
                throw new InvalidFileException("Invalid file destination.");
            }

            Files.write(targetPath, validated.bytes(), StandardOpenOption.CREATE_NEW);
            return new StoredFile(storedFilename, "notes/" + storedFilename);
        } catch (IOException ex) {
            throw new RuntimeException("Failed to save uploaded file securely.", ex);
        }
    }

    /**
     * Loads a stored note file safely as a Spring Resource.
     */
    public Resource loadAsResource(String storedFilename) {
        if (storedFilename == null || storedFilename.isBlank()
                || storedFilename.contains("..") || storedFilename.contains("/") || storedFilename.contains("\\")) {
            throw new ResourceNotFoundException("Note file not found.");
        }

        try {
            Path filePath = notesDir.resolve(storedFilename).normalize();
            if (!filePath.startsWith(notesDir) || !Files.exists(filePath) || !Files.isReadable(filePath)) {
                throw new ResourceNotFoundException("Note file is missing from storage.");
            }
            return new UrlResource(filePath.toUri());
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Note file could not be loaded.");
        }
    }

    /**
     * Removes a file from disk when a note is deleted (ignores missing files safely).
     */
    public void deleteQuietly(String storedFilename) {
        if (storedFilename == null || storedFilename.isBlank()) {
            return;
        }
        try {
            Path filePath = notesDir.resolve(storedFilename).normalize();
            if (filePath.startsWith(notesDir)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
            // Do not crash note deletion if file was already removed from disk
        }
    }

    public String computeSha256(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(bytes);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available in JVM.", ex);
        }
    }

    /**
     * Checks the actual first bytes ("magic bytes") of the file so renamed executables
     * or scripts (e.g., malware.exe renamed to notes.pdf) are strictly rejected.
     */
    private String detectMimeTypeByMagicBytes(byte[] bytes, String extension) {
        boolean isPdf = bytes.length >= 5
                && bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46 && bytes[4] == 0x2D; // %PDF-

        boolean isJpeg = bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;

        boolean isPng = bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A;

        boolean isWebp = bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';

        if ("pdf".equals(extension) && isPdf) {
            return "application/pdf";
        }
        if (("jpg".equals(extension) || "jpeg".equals(extension)) && isJpeg) {
            return "image/jpeg";
        }
        if ("png".equals(extension) && isPng) {
            return "image/png";
        }
        if ("webp".equals(extension) && isWebp) {
            return "image/webp";
        }

        throw new InvalidFileException("File content does not match a valid PDF, JPG, PNG, or WEBP file.");
    }

    private String sanitizeOriginalFilename(String raw) {
        if (raw == null || raw.isBlank()) {
            return "note";
        }
        // Strip any directory path sent by older browsers
        String name = Paths.get(raw.replace('\\', '/')).getFileName().toString();
        // Remove control chars, quotes, and newlines to prevent HTTP header injection
        name = name.replaceAll("[\\r\\n\"\\\\/:*?<>|]", "_").trim();
        if (name.length() > 200) {
            String ext = extractExtension(name);
            name = name.substring(0, 190) + (ext.isEmpty() ? "" : "." + ext);
        }
        return name.isEmpty() ? "note" : name;
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx <= 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    public record ValidatedFile(
            String originalFilename,
            String extension,
            String mimeType,
            long fileSize,
            String fileHash,
            byte[] bytes
    ) {
    }

    public record StoredFile(String storedFilename, String relativePath) {
    }
}
