package com.HimalayanAuto.CFMoto.serviceImpl;

import com.HimalayanAuto.CFMoto.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LocalImageStorageServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void storesImagesWithGeneratedNamesAndValidatesContent() throws IOException {
        byte[] png = {
                (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
                0x00, 0x00, 0x00, 0x00, 0x01, 0x02
        };
        LocalImageStorageService storage = new LocalImageStorageService(temporaryDirectory.toString());

        String name = storage.store(List.of(
                new MockMultipartFile("file", "../../script.svg", "image/svg+xml", png)
        )).getFirst();

        assertEquals(".png", name.substring(name.lastIndexOf('.')));
        assertArrayEquals(png, Files.readAllBytes(temporaryDirectory.resolve(name)));
    }

    @Test
    void rejectsUnsupportedContentAndOversizedFiles() {
        LocalImageStorageService storage = new LocalImageStorageService(temporaryDirectory.toString());
        MockMultipartFile svg = new MockMultipartFile(
                "file", "unsafe.svg", "image/svg+xml", "<svg/>".getBytes());
        MockMultipartFile oversized = new MockMultipartFile(
                "file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(BusinessException.class, () -> storage.store(List.of(svg)));
        assertThrows(BusinessException.class, () -> storage.store(List.of(oversized)));
    }
}
