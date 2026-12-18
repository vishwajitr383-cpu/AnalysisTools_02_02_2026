package com.careerportal.app.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;

@Service
public class LocalFileStorageService implements ResumeFileStorage {
    private final Path root;

    public LocalFileStorageService(@Value("${careerportal.storage.path}") String storagePath) {
        this.root = Path.of(storagePath).toAbsolutePath().normalize();
    }

    @Override
    public String store(byte[] bytes, String extension) {
        String key = UUID.randomUUID() + extension;
        Path destination = resolve(key);
        try {
            Files.createDirectories(root);
            Files.write(destination, bytes);
            return key;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    INTERNAL_SERVER_ERROR,
                    "Resume could not be saved to file storage.",
                    exception
            );
        }
    }

    @Override
    public byte[] read(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    INTERNAL_SERVER_ERROR,
                    "Resume file is unavailable.",
                    exception
            );
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    INTERNAL_SERVER_ERROR,
                    "Resume file could not be removed from storage.",
                    exception
            );
        }
    }

    private Path resolve(String key) {
        Path resolved = root.resolve(key).normalize();
        if (!resolved.startsWith(root) || key.contains("/") || key.contains("\\")) {
            throw new IllegalArgumentException("Invalid storage key.");
        }
        return resolved;
    }
}
