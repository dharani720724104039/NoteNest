
package com.notenest.service;

import com.notenest.config.UploadProperties;
import com.notenest.exception.InvalidFileException;
import com.notenest.exception.ResourceNotFoundException;

import jakarta.annotation.PostConstruct;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log =
            LoggerFactory.getLogger(FileStorageService.class);

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "jpg", "jpeg", "png", "webp");

    private final Path notesDir;
    private final long maxFileSizeBytes;
    private final RestClient restClient;

    @Value("${SUPABASE_URL:}")
    private String supabaseUrl;

    @Value("${SUPABASE_BUCKET:}")
    private String supabaseBucket;

    @Value("${SUPABASE_SERVICE_ROLE_KEY:}")
    private String supabaseSecretKey;

    private boolean supabaseEnabled;

    public FileStorageService(UploadProperties uploadProperties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();

        this.notesDir = Paths.get(uploadProperties.getDir())
                .toAbsolutePath()
                .normalize()
                .resolve("notes")
                .normalize();

        this.maxFileSizeBytes =
                uploadProperties.getMaxFileSizeBytes();

        try {
            Files.createDirectories(notesDir);

            if (!Files.isDirectory(notesDir)
                    || !Files.isWritable(notesDir)) {
                throw new IllegalStateException(
                        "Upload directory is not writable: " + notesDir
                );
            }

            log.info("Local note upload directory initialized.");

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not initialize upload directory.",
                    ex
            );
        }
    }

    @PostConstruct
    public void initializeStorage() {

        boolean hasUrl = supabaseUrl != null && !supabaseUrl.isBlank();
        boolean hasBucket = supabaseBucket != null && !supabaseBucket.isBlank();
        boolean hasKey = supabaseSecretKey != null && !supabaseSecretKey.isBlank();

        if (!hasUrl && !hasBucket && !hasKey) {
            supabaseEnabled = false;
            log.warn("Supabase is not configured. Using local file storage (ephemeral on container restarts).");
            return;
        }

        if (!hasUrl || !hasBucket || !hasKey) {
            throw new IllegalStateException(
                    "Supabase configuration is incomplete. Check SUPABASE_URL, SUPABASE_BUCKET and SUPABASE_SERVICE_ROLE_KEY."
            );
        }

        supabaseUrl = supabaseUrl.trim().replaceAll("/+$", "");
        supabaseBucket = supabaseBucket.trim();
        supabaseSecretKey = supabaseSecretKey.trim();

        if (!supabaseUrl.startsWith("https://") && !supabaseUrl.startsWith("http://")) {
            throw new IllegalStateException("SUPABASE_URL must start with https:// or http://.");
        }

        supabaseEnabled = true;
        log.info("Supabase Storage integration initialized for bucket '{}'.", supabaseBucket);
    }

    public boolean isSupabaseEnabled() {
        return supabaseEnabled;
    }

    public ValidatedFile validateAndHash(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new InvalidFileException(
                    "Please choose a file to upload."
            );
        }

        if (file.getSize() > maxFileSizeBytes) {
            throw new InvalidFileException(
                    "File exceeds the maximum allowed size of 10 MB."
            );
        }

        String originalFilename =
                sanitizeOriginalFilename(file.getOriginalFilename());

        String extension = extractExtension(originalFilename);

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new InvalidFileException(
                    "Only PDF, JPG, JPEG, PNG and WEBP files are allowed."
            );
        }

        try {
            byte[] bytes = file.getBytes();

            if (bytes.length == 0 || bytes.length > maxFileSizeBytes) {
                throw new InvalidFileException("Invalid file size.");
            }

            String mimeType =
                    detectMimeTypeByMagicBytes(bytes, extension);

            String hash = computeSha256(bytes);

            return new ValidatedFile(
                    originalFilename,
                    extension,
                    mimeType,
                    bytes.length,
                    hash,
                    bytes
            );

        } catch (IOException ex) {
            throw new InvalidFileException(
                    "File content does not match a valid PDF, JPG, PNG, or WEBP file."
            );
        }
    }

    public StoredFile save(ValidatedFile validated) {

        String storedFilename =
                UUID.randomUUID() + "." + validated.extension();

        String objectPath = "notes/" + storedFilename;

        if (supabaseEnabled) {
            try {
                String encodedPath =
                        UriUtils.encodePath(objectPath, StandardCharsets.UTF_8);

                ResponseEntity<Void> response = restClient.post()
                        .uri(supabaseUrl + "/storage/v1/object/"
                                + supabaseBucket + "/" + encodedPath)
                        .header("apikey", supabaseSecretKey)
                        .header("Authorization", "Bearer " + supabaseSecretKey)
                        .header("x-upsert", "false")
                        .contentType(MediaType.parseMediaType(validated.mimeType()))
                        .body(validated.bytes())
                        .retrieve()
                        .toBodilessEntity();

                if (!response.getStatusCode().is2xxSuccessful()) {
                    throw new RuntimeException("Unexpected Supabase upload status: " + response.getStatusCode());
                }

                log.info("Uploaded object '{}' ({} bytes) to Supabase bucket '{}'.",
                        objectPath, validated.fileSize(), supabaseBucket);

                return new StoredFile(storedFilename, objectPath);

            } catch (RestClientResponseException ex) {
                log.error("Supabase upload failed for '{}' in bucket '{}' with HTTP {}.",
                        objectPath, supabaseBucket, ex.getStatusCode().value());
                throw new RuntimeException(
                        "Failed to save uploaded file securely.",
                        ex
                );
            } catch (RestClientException ex) {
                log.error("Supabase upload failed for '{}' in bucket '{}': {}",
                        objectPath, supabaseBucket, ex.getMessage());
                throw new RuntimeException(
                        "Failed to save uploaded file securely.",
                        ex
                );
            }
        }

        try {
            Files.createDirectories(notesDir);

            Path targetPath =
                    notesDir.resolve(storedFilename).normalize();

            if (!targetPath.startsWith(notesDir)) {
                throw new InvalidFileException("Invalid file destination.");
            }

            Files.write(
                    targetPath,
                    validated.bytes(),
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );

            log.info("Note file saved locally: {}", storedFilename);

            return new StoredFile(storedFilename, objectPath);

        } catch (IOException ex) {
            log.error("Failed to save note file locally.", ex);
            throw new RuntimeException(
                    "Failed to save uploaded file securely.",
                    ex
            );
        }
    }

    public Resource loadAsResource(String storedFilename) {

        validateStoredFilename(storedFilename);

        if (supabaseEnabled) {
            try {
                String objectPath = "notes/" + storedFilename;

                String encodedPath =
                        UriUtils.encodePath(objectPath, StandardCharsets.UTF_8);

                byte[] bytes = restClient.get()
                        .uri(supabaseUrl + "/storage/v1/object/authenticated/"
                                + supabaseBucket + "/" + encodedPath)
                        .header("apikey", supabaseSecretKey)
                        .header("Authorization", "Bearer " + supabaseSecretKey)
                        .retrieve()
                        .body(byte[].class);

                if (bytes == null || bytes.length == 0) {
                    throw new ResourceNotFoundException(
                            "Note file is missing from storage."
                    );
                }

                log.info("Retrieved object '{}' ({} bytes) from Supabase bucket '{}'.",
                        objectPath, bytes.length, supabaseBucket);

                return new ByteArrayResource(bytes);

            } catch (RestClientResponseException ex) {
                if (ex.getStatusCode().value() == 404) {
                    log.warn("Supabase object not found (404) for 'notes/{}' in bucket '{}'.",
                            storedFilename, supabaseBucket);
                    throw new ResourceNotFoundException(
                            "Note file is missing from storage."
                    );
                }

                log.error("Supabase retrieval failed for 'notes/{}' in bucket '{}' with HTTP {}.",
                        storedFilename, supabaseBucket, ex.getStatusCode().value());
                throw new ResourceNotFoundException(
                        "Note file could not be loaded."
                );

            } catch (RestClientException ex) {
                log.error("Supabase retrieval failed for 'notes/{}' in bucket '{}': {}",
                        storedFilename, supabaseBucket, ex.getMessage());
                throw new ResourceNotFoundException(
                        "Note file could not be loaded."
                );
            }
        }

        try {
            Path filePath =
                    notesDir.resolve(storedFilename).normalize();

            if (!filePath.startsWith(notesDir)
                    || !Files.exists(filePath)
                    || !Files.isRegularFile(filePath)
                    || !Files.isReadable(filePath)) {

                throw new ResourceNotFoundException(
                        "Note file is missing from storage."
                );
            }

            return new UrlResource(filePath.toUri());

        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException(
                    "Note file could not be loaded."
            );
        }
    }

    public void deleteQuietly(String storedFilename) {

        if (storedFilename == null || storedFilename.isBlank()) {
            return;
        }

        try {
            validateStoredFilename(storedFilename);

            if (supabaseEnabled) {
                String objectPath = "notes/" + storedFilename;

                restClient.method(org.springframework.http.HttpMethod.DELETE)
                        .uri(supabaseUrl + "/storage/v1/object/" + supabaseBucket)
                        .header("apikey", supabaseSecretKey)
                        .header("Authorization", "Bearer " + supabaseSecretKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("prefixes", List.of(objectPath)))
                        .retrieve()
                        .toBodilessEntity();

                log.info("Deleted object '{}' from Supabase bucket '{}'.", objectPath, supabaseBucket);
                return;
            }

            Path filePath =
                    notesDir.resolve(storedFilename).normalize();

            if (filePath.startsWith(notesDir)) {
                Files.deleteIfExists(filePath);
            }

        } catch (RestClientResponseException ex) {
            log.warn("Supabase deletion failed for 'notes/{}' in bucket '{}' with HTTP {}.",
                    storedFilename, supabaseBucket, ex.getStatusCode().value());
        } catch (IOException | RestClientException | ResourceNotFoundException ex) {
            log.warn("Could not delete note file 'notes/{}': {}", storedFilename, ex.getMessage());
        }
    }

    private void validateStoredFilename(String storedFilename) {

        if (storedFilename == null
                || storedFilename.isBlank()
                || storedFilename.contains("..")
                || storedFilename.contains("/")
                || storedFilename.contains("\\")) {

            throw new ResourceNotFoundException("Note file not found.");
        }
    }

    public String computeSha256(byte[] bytes) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(digest.digest(bytes));

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "SHA-256 algorithm not available.",
                    ex
            );
        }
    }

    private String detectMimeTypeByMagicBytes(
            byte[] bytes,
            String extension
    ) {

        boolean isPdf =
                bytes.length >= 5
                && bytes[0] == 0x25
                && bytes[1] == 0x50
                && bytes[2] == 0x44
                && bytes[3] == 0x46
                && bytes[4] == 0x2D;

        boolean isJpeg =
                bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF;

        boolean isPng =
                bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 0x50
                && bytes[2] == 0x4E
                && bytes[3] == 0x47
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A;

        boolean isWebp =
                bytes.length >= 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P';

        if ("pdf".equals(extension) && isPdf) return "application/pdf";

        if (("jpg".equals(extension) || "jpeg".equals(extension))
                && isJpeg) return "image/jpeg";

        if ("png".equals(extension) && isPng) return "image/png";

        if ("webp".equals(extension) && isWebp) return "image/webp";

        throw new InvalidFileException(
                "File content does not match a valid PDF, JPG, PNG, or WEBP file."
        );
    }

    private String sanitizeOriginalFilename(String raw) {

        if (raw == null || raw.isBlank()) return "note";

        String name = raw.replace('\\', '/');

        name = Paths.get(name).getFileName().toString();

        name = name.replaceAll(
                "[\\r\\n\"\\\\/:*?<>|]",
                "_"
        ).trim();

        if (name.length() > 200) {
            name = name.substring(0, 200);
        }

        return name.isEmpty() ? "note" : name;
    }

    private String extractExtension(String filename) {

        int index = filename.lastIndexOf('.');

        if (index <= 0 || index == filename.length() - 1) {
            return "";
        }

        return filename.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    public record ValidatedFile(
            String originalFilename,
            String extension,
            String mimeType,
            long fileSize,
            String fileHash,
            byte[] bytes
    ) {}

    public record StoredFile(
            String storedFilename,
            String relativePath
    ) {}
}
