package com.conectauce.clasificados.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.conectauce.common.error.BadRequestException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

class LocalClassifiedImageStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldStoreLoadAndDeleteValidImage() throws Exception {
        LocalClassifiedImageStorage storage = new LocalClassifiedImageStorage(tempDir.toString());
        byte[] content = new byte[] {(byte) 137, 80, 78, 71, 13, 10, 26, 10};
        MockMultipartFile file = new MockMultipartFile("file", "foto.png", "image/png", content);

        StoredImage stored = storage.store(file);

        assertTrue(stored.storageKey().endsWith(".png"));
        assertEquals("image/png", stored.contentType());
        assertEquals(content.length, stored.sizeBytes());

        Resource resource = storage.loadAsResource(stored.storageKey());
        assertTrue(resource.exists());
        assertTrue(resource.isReadable());

        storage.deleteQuietly(stored.storageKey());
        assertFalse(Files.exists(tempDir.resolve(stored.storageKey())));
    }

    @Test
    void shouldRejectUnsupportedMimeType() {
        LocalClassifiedImageStorage storage = new LocalClassifiedImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[] {1, 2, 3});

        assertThrows(BadRequestException.class, () -> storage.store(file));
    }

    @Test
    void shouldRejectEmptyFile() {
        LocalClassifiedImageStorage storage = new LocalClassifiedImageStorage(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "vacio.jpg", "image/jpeg", new byte[0]);

        assertThrows(BadRequestException.class, () -> storage.store(file));
    }
}
