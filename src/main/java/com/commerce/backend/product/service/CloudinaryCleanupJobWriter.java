package com.commerce.backend.product.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.commerce.backend.product.entity.CloudinaryCleanupJob;
import com.commerce.backend.product.repository.CloudinaryCleanupJobRepository;

@Service
public class CloudinaryCleanupJobWriter {

    private final CloudinaryCleanupJobRepository repository;

    public CloudinaryCleanupJobWriter(
            CloudinaryCleanupJobRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enqueue(String publicId) {

        if (publicId == null || publicId.isBlank()) {
            throw new IllegalArgumentException(
                    "Cloudinary public ID cannot be empty."
            );
        }

        CloudinaryCleanupJob job = new CloudinaryCleanupJob();

        job.setPublicId(publicId);
        job.setStatus("PENDING");
        job.setAttempts(0);

        repository.save(job);
    }
}