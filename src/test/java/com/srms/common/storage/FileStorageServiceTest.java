package com.srms.common.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.srms.common.exception.BusinessRuleException;
import com.srms.config.AppProperties;

class FileStorageServiceTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};

    @TempDir
    Path tempDir;

    private FileStorageService service;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties("Smart Resort",
                new AppProperties.Billing(new BigDecimal("10"), new BigDecimal("5")),
                new AppProperties.Booking(24),
                new AppProperties.Storage(tempDir.toString()));
        service = new FileStorageService(properties);
    }

    @Test
    void detectsSupportedImageTypesFromContent() {
        assertThat(FileStorageService.detectExtension(PNG)).isEqualTo("png");
        assertThat(FileStorageService.detectExtension(JPEG)).isEqualTo("jpg");
        assertThat(FileStorageService.detectExtension(WEBP)).isEqualTo("webp");
        assertThat(FileStorageService.detectExtension("<svg></svg>".getBytes(StandardCharsets.UTF_8))).isNull();
        assertThat(FileStorageService.detectExtension(new byte[0])).isNull();
    }

    @Test
    void storesImageUnderRandomNameWithDetectedExtension() throws IOException {
        // The name and content type sent by the browser are ignored: the file is really a PNG.
        MockMultipartFile upload = new MockMultipartFile("images", "../../evil.exe", "application/octet-stream", PNG);

        String stored = service.storeImage(upload, "rooms");

        assertThat(stored).endsWith(".png").doesNotContain("evil").doesNotContain("..");
        assertThat(Files.exists(tempDir.resolve("rooms").resolve(stored))).isTrue();
    }

    @Test
    void rejectsFilesThatAreNotImages() {
        MockMultipartFile fake = new MockMultipartFile("images", "photo.png", "image/png",
                "just some text pretending to be an image".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.storeImage(fake, "rooms")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void rejectsEmptyAndOversizedFiles() {
        MockMultipartFile empty = new MockMultipartFile("images", "a.png", "image/png", new byte[0]);
        byte[] big = new byte[(int) FileStorageService.MAX_IMAGE_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        MockMultipartFile tooBig = new MockMultipartFile("images", "big.png", "image/png", big);

        assertThatThrownBy(() -> service.storeImage(empty, "rooms")).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.storeImage(tooBig, "rooms")).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deleteCannotEscapeTheUploadFolder() throws IOException {
        Path uploadRoot = tempDir.resolve("uploads");
        Files.createDirectories(uploadRoot.resolve("rooms"));
        Path secret = Files.writeString(tempDir.resolve("secret.txt"), "keep me");
        Path inside = Files.writeString(uploadRoot.resolve("rooms").resolve("photo.png"), "x");
        AppProperties properties = new AppProperties("Smart Resort",
                new AppProperties.Billing(new BigDecimal("10"), new BigDecimal("5")),
                new AppProperties.Booking(24),
                new AppProperties.Storage(uploadRoot.toString()));
        FileStorageService scoped = new FileStorageService(properties);

        scoped.deleteQuietly("rooms", "../../secret.txt");
        scoped.deleteQuietly("rooms", "photo.png");

        assertThat(Files.exists(secret)).isTrue();      // outside the upload folder: untouched
        assertThat(Files.exists(inside)).isFalse();     // inside the upload folder: removed
    }
}
