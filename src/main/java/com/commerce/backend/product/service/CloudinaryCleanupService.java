package com.commerce.backend.product.service;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.commerce.backend.product.entity.CloudinaryCleanupJob;
import com.commerce.backend.product.repository.CloudinaryCleanupJobRepository;

@Service
public class CloudinaryCleanupService {

    private static final int BATCH_SIZE = 20;

    private final CloudinaryCleanupJobRepository repository;
    private final CloudinaryCleanupJobProcessor processor;

    public CloudinaryCleanupService(
            CloudinaryCleanupJobRepository repository,
            CloudinaryCleanupJobProcessor processor) {

        this.repository = repository;
        this.processor = processor;
    }

    @Scheduled(fixedDelay = 60000)
    public void processPendingJobs() {

        List<CloudinaryCleanupJob> jobs =
                repository
                        .findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                                "PENDING",
                                Instant.now(),
                                PageRequest.of(0, BATCH_SIZE)
                        );

        for (CloudinaryCleanupJob job : jobs) {

            processor.processJob(job.getId());
        }
    }
}