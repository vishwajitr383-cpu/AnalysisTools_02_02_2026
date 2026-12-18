package com.careerportal.app.service;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.util.UUID;

@Service
@Primary
@ConditionalOnProperty(name = "careerportal.storage.provider", havingValue = "s3")
public class S3FileStorageService implements ResumeFileStorage {
    private final S3Client client;
    private final String bucket;

    public S3FileStorageService(
            @Value("${careerportal.storage.s3.bucket}") String bucket,
            @Value("${careerportal.storage.s3.region}") String region,
            @Value("${careerportal.storage.s3.endpoint:}") String endpoint
    ) {
        if (bucket.isBlank()) {
            throw new IllegalStateException("S3_BUCKET is required when FILE_STORAGE_PROVIDER=s3.");
        }
        var builder = S3Client.builder().region(Region.of(region));
        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }
        this.client = builder.build();
        this.bucket = bucket;
    }

    @Override
    public String store(byte[] bytes, String extension) {
        String key = UUID.randomUUID() + extension;
        try {
            client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType("application/octet-stream")
                            .build(),
                    RequestBody.fromBytes(bytes)
            );
            return key;
        } catch (SdkException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Resume could not be saved to S3 storage.",
                    exception
            );
        }
    }

    @Override
    public byte[] read(String key) {
        validateKey(key);
        try {
            return client.getObjectAsBytes(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build()).asByteArray();
        } catch (SdkException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Resume file is unavailable in S3 storage.",
                    exception
            );
        }
    }

    @Override
    public void delete(String key) {
        validateKey(key);
        try {
            client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        } catch (SdkException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Resume file could not be removed from S3 storage.",
                    exception
            );
        }
    }

    @PreDestroy
    public void close() {
        client.close();
    }

    private void validateKey(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}\\.(pdf|docx)")) {
            throw new IllegalArgumentException("Invalid S3 storage key.");
        }
    }
}
