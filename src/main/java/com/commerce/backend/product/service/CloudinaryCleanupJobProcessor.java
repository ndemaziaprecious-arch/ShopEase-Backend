package com.commerce.backend.product.service;

import java.time.Instant;
import java.util.UUID;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import com.commerce.backend.product.entity.CloudinaryCleanupJob;
import com.commerce.backend.product.repository.CloudinaryCleanupJobRepository;

@Service
public class CloudinaryCleanupJobProcessor {

    private final Cloudinary cloudinary;
    private final CloudinaryCleanupJobRepository repository;

    public CloudinaryCleanupJobProcessor(
            Cloudinary cloudinary,
            CloudinaryCleanupJobRepository repository) {

        this.cloudinary = cloudinary;
        this.repository = repository;
    }

    @Transactional
    public void processJob(UUID jobId) {

        CloudinaryCleanupJob job = repository.findByIdForUpdate(jobId)
                .orElse(null);

        if (job == null || !"PENDING".equals(job.getStatus())) {
            return;
        }

        if (job.getNextAttemptAt().isAfter(Instant.now())) {
            return;
        }

        try {

            Map<?, ?> result = cloudinary.uploader().destroy(
                    job.getPublicId(),
                    ObjectUtils.asMap("resource_type", "image")
            );

            Object resultStatus = result.get("result");

            // Cloudinary can return "not found" if the resource
            // was already deleted. That is also a successful cleanup.
            if (!"ok".equals(resultStatus)
                    && !"not found".equals(resultStatus)) {

                throw new IllegalStateException(
                        "Cloudinary did not confirm image deletion."
                );
            }

            job.setStatus("COMPLETED");
            job.setLastError(null);

        } catch (Exception exception) {

            int attempts = job.getAttempts() + 1;

            job.setAttempts(attempts);

            long delayMinutes = Math.min(
                    1L << Math.min(attempts - 1, 10),
                    1440L
            );

            job.setNextAttemptAt(
                    Instant.now().plusSeconds(delayMinutes * 60)
            );

            String error = exception.getMessage();

            if (error == null || error.isBlank()) {
                error = exception.getClass().getSimpleName();
            }

            job.setLastError(
                    error.length() > 2000
                            ? error.substring(0, 2000)
                            : error
            );
        }

        repository.save(job);
    }
}