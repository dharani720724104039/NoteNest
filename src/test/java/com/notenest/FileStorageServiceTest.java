package com.notenest;

import com.notenest.config.UploadProperties;
import com.notenest.exception.InvalidFileException;
import com.notenest.exception.ResourceNotFoundException;
import com.notenest.service.FileStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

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
}
