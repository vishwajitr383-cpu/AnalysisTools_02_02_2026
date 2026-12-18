package com.careerportal.app.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@Primary
@ConditionalOnProperty(name = "careerportal.storage.provider", havingValue = "cloudinary")
public class CloudinaryFileStorageService implements ResumeFileStorage {
    private static final String STORAGE_KEY_PREFIX = "cloudinary:";
    private static final String PUBLIC_ID_PREFIX = "careerportal/resumes/";
    private static final int MAX_FILE_BYTES = 5 * 1024 * 1024;
    private static final String PUBLIC_ID_PATTERN =
            "careerportal/resumes/[0-9a-fA-F-]{36}\\.(pdf|docx)";

    private final Cloudinary cloudinary;
    private final LocalFileStorageService localStorage;
    private final HttpClient httpClient;

    public CloudinaryFileStorageService(
            @Value("${careerportal.storage.cloudinary.cloud-name}") String cloudName,
            @Value("${careerportal.storage.cloudinary.api-key}") String apiKey,
            @Value("${careerportal.storage.cloudinary.api-secret}") String apiSecret,
            LocalFileStorageService localStorage
    ) {
        if (cloudName.isBlank() || apiKey.isBlank() || apiSecret.isBlank()) {
            throw new IllegalStateException(
                    "CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, and CLOUDINARY_API_SECRET "
                            + "are required when FILE_STORAGE_PROVIDER=cloudinary."
            );
        }
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
        this.localStorage = localStorage;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public String store(byte[] bytes, String extension) {
        if (!".pdf".equals(extension) && !".docx".equals(extension)) {
            throw new IllegalArgumentException("Unsupported resume file extension.");
        }
        String publicId = PUBLIC_ID_PREFIX + UUID.randomUUID() + extension;
        try {
            cloudinary.uploader().upload(bytes, ObjectUtils.asMap(
                    "resource_type", "raw",
                    "type", "private",
                    "public_id", publicId,
                    "overwrite", false
            ));
            return STORAGE_KEY_PREFIX + publicId;
        } catch (IOException exception) {
            throw storageFailure("Resume could not be uploaded to Cloudinary.", exception);
        }
    }

    @Override
    public byte[] read(String key) {
        if (!key.startsWith(STORAGE_KEY_PREFIX)) {
            return localStorage.read(key);
        }
        String publicId = cloudinaryPublicId(key);
        final String downloadUrl;
        try {
            downloadUrl = cloudinary.privateDownload(
                    publicId,
                    null,
                    ObjectUtils.asMap(
                            "resource_type", "raw",
                            "type", "private",
                            "expires_at", Instant.now().plusSeconds(300).getEpochSecond()
                    )
            );
        } catch (Exception exception) {
            throw storageFailure("Resume download URL could not be created.", exception);
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(downloadUrl))
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );
            try (InputStream body = response.body()) {
                if (response.statusCode() != 200) {
                    throw storageFailure("Resume file is unavailable in Cloudinary.", null);
                }
                byte[] bytes = body.readNBytes(MAX_FILE_BYTES + 1);
                if (bytes.length > MAX_FILE_BYTES) {
                    throw storageFailure("Cloudinary returned an oversized resume file.", null);
                }
                return bytes;
            }
        } catch (IOException exception) {
            throw storageFailure("Resume file could not be downloaded from Cloudinary.", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw storageFailure("Resume file download from Cloudinary was interrupted.", exception);
        }
    }

    @Override
    public void delete(String key) {
        if (!key.startsWith(STORAGE_KEY_PREFIX)) {
            localStorage.delete(key);
            return;
        }
        String publicId = cloudinaryPublicId(key);
        try {
            Map<?, ?> result = cloudinary.uploader().destroy(
                    publicId,
                    ObjectUtils.asMap(
                            "resource_type", "raw",
                            "type", "private",
                            "invalidate", true
                    )
            );
            Object status = result.get("result");
            if (!"ok".equals(status) && !"not found".equals(status)) {
                throw storageFailure("Resume could not be removed from Cloudinary.", null);
            }
        } catch (IOException exception) {
            throw storageFailure("Resume could not be removed from Cloudinary.", exception);
        }
    }

    private String cloudinaryPublicId(String key) {
        String publicId = key.substring(STORAGE_KEY_PREFIX.length());
        if (!publicId.matches(PUBLIC_ID_PATTERN)) {
            throw new IllegalArgumentException("Invalid Cloudinary storage key.");
        }
        return publicId;
    }

    private ResponseStatusException storageFailure(String message, Exception cause) {
        return new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, message, cause);
    }
}
