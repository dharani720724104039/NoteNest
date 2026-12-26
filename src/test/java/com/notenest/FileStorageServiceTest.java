package com.notenest;

import com.notenest.config.UploadProperties;
import com.notenest.exception.InvalidFileException;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.service.FileStorageService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {

    @TempDir
    Path tempDir;

    private FileStorageService storage;

    @BeforeEach
    void setUp() {
        UploadProperties props = new UploadProperties();
        props.setDir(tempDir.toString());
        props.setMaxFileSizeBytes(10L * 1024L * 1024L);
        storage = new FileStorageService(props);
    }

    private byte[] validPdfBytes(String marker) {
        return ("%PDF-1.4\n%NoteNest " + marker + "\n%%EOF").getBytes(StandardCharsets.ISO_8859_1);
    }

    private byte[] validPngBytes() {
        return new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D};
    }

    private byte[] validJpegBytes() {
        return new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
    }

    private byte[] validWebpBytes() {
        return new byte[]{'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};
    }

    @Test
    void acceptsValidPdfAndImageMagicBytesAndProducesSameHashForRenamedFile() {
        MockMultipartFile pdf1 = new MockMultipartFile("file", "dbms.pdf", "application/pdf", validPdfBytes("same"));
        MockMultipartFile pdf2 = new MockMultipartFile("file", "renamed.pdf", "application/pdf", validPdfBytes("same"));
        MockMultipartFile png = new MockMultipartFile("file", "page1.png", "image/png", validPngBytes());
        MockMultipartFile jpg = new MockMultipartFile("file", "scan.jpg", "image/jpeg", validJpegBytes());
        MockMultipartFile webp = new MockMultipartFile("file", "diagram.webp", "image/webp", validWebpBytes());

        var v1 = storage.validateAndHash(pdf1);
        var v2 = storage.validateAndHash(pdf2);
        assertThat(v1.mimeType()).isEqualTo("application/pdf");
        assertThat(v1.fileHash()).hasSize(64).isEqualTo(v2.fileHash());

        assertThat(storage.validateAndHash(png).mimeType()).isEqualTo("image/png");
        assertThat(storage.validateAndHash(jpg).mimeType()).isEqualTo("image/jpeg");
        assertThat(storage.validateAndHash(webp).mimeType()).isEqualTo("image/webp");
    }

    @Test
    void rejectsSpoofedMagicBytesUnsupportedExtensionsOversizedAndEmptyFiles() {
        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "MZ_not_a_real_pdf".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> storage.validateAndHash(spoofedPdf))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("does not match a valid");

        MockMultipartFile exe = new MockMultipartFile(
                "file", "virus.exe", "application/octet-stream", validPdfBytes("trick"));
        assertThatThrownBy(() -> storage.validateAndHash(exe))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("Only PDF");

        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThatThrownBy(() -> storage.validateAndHash(empty))
                .isInstanceOf(InvalidFileException.class);

        byte[] tooBig = new byte[10 * 1024 * 1024 + 1];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.ISO_8859_1), 0, tooBig, 0, 5);
        MockMultipartFile oversized = new MockMultipartFile("file", "huge.pdf", "application/pdf", tooBig);
        assertThatThrownBy(() -> storage.validateAndHash(oversized))
                .isInstanceOf(InvalidFileException.class)
                .hasMessageContaining("10 MB");
    }

    @Test
    void blocksPathTraversalAttemptsWhenLoadingFiles() {
        assertThatThrownBy(() -> storage.loadAsResource("../../application.properties"))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> storage.loadAsResource("..\\secret.txt"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void supabaseStorageUploadDownloadAndDeleteWorkEndToEnd() throws Exception {
        Map<String, byte[]> remoteObjects = new ConcurrentHashMap<>();
        AtomicReference<String> lastAuthHeader = new AtomicReference<>();
        AtomicReference<String> lastDeleteBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/storage/v1/object/", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            lastAuthHeader.set(exchange.getRequestHeaders().getFirst("Authorization"));

            if ("POST".equals(method) && path.startsWith("/storage/v1/object/notenest-files/")) {
                String key = path.substring("/storage/v1/object/notenest-files/".length());
                byte[] body = exchange.getRequestBody().readAllBytes();
                remoteObjects.put(key, body);
                byte[] resp = ("{\"Key\":\"notenest-files/" + key + "\"}").getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, resp.length);
                exchange.getResponseBody().write(resp);
                exchange.close();
                return;
            }

            if ("GET".equals(method) && path.startsWith("/storage/v1/object/authenticated/notenest-files/")) {
                String key = path.substring("/storage/v1/object/authenticated/notenest-files/".length());
                byte[] data = remoteObjects.get(key);
                if (data == null) {
                    byte[] notFound = "{\"error\":\"Object not found\"}".getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(404, notFound.length);
                    exchange.getResponseBody().write(notFound);
                } else {
                    exchange.sendResponseHeaders(200, data.length);
                    exchange.getResponseBody().write(data);
                }
                exchange.close();
                return;
            }

            if ("DELETE".equals(method) && "/storage/v1/object/notenest-files".equals(path)) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                lastDeleteBody.set(body);
                remoteObjects.keySet().removeIf(body::contains);
                byte[] ok = "[]".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, ok.length);
                exchange.getResponseBody().write(ok);
                exchange.close();
                return;
            }

            exchange.sendResponseHeaders(400, -1);
            exchange.close();
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
            // Include whitespace to verify trimming works cleanly
            ReflectionTestUtils.setField(storage, "supabaseUrl", " " + baseUrl + " ");
            ReflectionTestUtils.setField(storage, "supabaseBucket", " notenest-files ");
            ReflectionTestUtils.setField(storage, "supabaseSecretKey", " test-service-role-key ");
            storage.initializeStorage();
            assertThat(storage.isSupabaseEnabled()).isTrue();

            byte[] pdfContent = validPdfBytes("supabase-persistence-check");
            MockMultipartFile pdf = new MockMultipartFile("file", "lecture.pdf", "application/pdf", pdfContent);
            var validated = storage.validateAndHash(pdf);
            var stored = storage.save(validated);

            assertThat(stored.relativePath()).isEqualTo("notes/" + stored.storedFilename());
            assertThat(remoteObjects).containsKey("notes/" + stored.storedFilename());
            assertThat(lastAuthHeader.get()).isEqualTo("Bearer test-service-role-key");

            // Retrieve via authenticated endpoint
            Resource loaded = storage.loadAsResource(stored.storedFilename());
            assertThat(loaded.getContentAsByteArray()).isEqualTo(pdfContent);

            // Delete via Supabase batch prefix endpoint
            storage.deleteQuietly(stored.storedFilename());
            assertThat(lastDeleteBody.get()).contains("notes/" + stored.storedFilename());
            assertThat(remoteObjects).doesNotContainKey("notes/" + stored.storedFilename());

            // Subsequent load must report missing
            assertThatThrownBy(() -> storage.loadAsResource(stored.storedFilename()))
                    .isInstanceOf(ResourceNotFoundException.class);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void incompleteSupabaseConfigurationFailsFast() {
        ReflectionTestUtils.setField(storage, "supabaseUrl", "https://example.supabase.co");
        ReflectionTestUtils.setField(storage, "supabaseBucket", "notenest-files");
        ReflectionTestUtils.setField(storage, "supabaseSecretKey", "");
        assertThatThrownBy(() -> storage.initializeStorage())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("incomplete");
    }
}
