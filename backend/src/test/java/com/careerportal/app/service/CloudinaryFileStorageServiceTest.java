package com.careerportal.app.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CloudinaryFileStorageServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void continuesReadingAndDeletingPreviouslyStoredLocalResumes() {
        LocalFileStorageService localStorage = new LocalFileStorageService(tempDir.toString());
        CloudinaryFileStorageService cloudinaryStorage = new CloudinaryFileStorageService(
                "test-cloud",
                "test-key",
                "test-secret",
                localStorage
        );
        byte[] content = {1, 2, 3};
        String legacyKey = localStorage.store(content, ".pdf");

        assertArrayEquals(content, cloudinaryStorage.read(legacyKey));

        cloudinaryStorage.delete(legacyKey);
        assertThrows(ResponseStatusException.class, () -> cloudinaryStorage.read(legacyKey));
    }
}
