package com.commerce.backend.seller.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.commerce.backend.seller.dto.SellerApplicationRequestDto;
import com.commerce.backend.seller.dto.SellerResponseDto;
import com.commerce.backend.seller.dto.SellerReviewDecision;
import com.commerce.backend.seller.dto.SellerReviewRequestDto;
import com.commerce.backend.seller.entity.Seller;
import com.commerce.backend.seller.entity.SellerStatus;
import com.commerce.backend.seller.mapper.SellerMapper;
import com.commerce.backend.seller.repository.SellerRepository;
import com.commerce.backend.user.entity.User;
import com.commerce.backend.user.entity.UserStatus;
import com.commerce.backend.user.service.UserService;

@Service
public class SellerService {

    private final SellerRepository sellerRepository;
    private final UserService userService;
    private final SellerMapper sellerMapper;

    public SellerService(
            SellerRepository sellerRepository,
            UserService userService,
            SellerMapper sellerMapper) {

        this.sellerRepository = sellerRepository;
        this.userService = userService;
        this.sellerMapper = sellerMapper;
    }

    // CUSTOMER: Submit seller application
    @Transactional
    public SellerResponseDto applyToBecomeSeller(
            UUID userId,
            SellerApplicationRequestDto request) {

        User user = userService.findById(userId);

        if (user.getAccountStatus() != UserStatus.ACTIVE
                || !user.isEmailVerified()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Your account must be active and email verified."
            );
        }

        if (sellerRepository.existsByUser_Id(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already submitted a seller application."
            );
        }

        Seller seller = new Seller();

        seller.setUser(user);
        seller.setBusinessName(request.businessName().trim());

        seller.setBusinessEmail(
                request.businessEmail().trim().toLowerCase(Locale.ROOT)
        );

        seller.setBusinessPhone(request.businessPhone().trim());

        seller.setBusinessRegistrationNumber(
                request.businessRegistrationNumber() == null
                        ? null
                        : request.businessRegistrationNumber().trim()
        );

        seller.setBusinessAddress(request.businessAddress().trim());

        seller.setBusinessDescription(
                request.businessDescription() == null
                        ? null
                        : request.businessDescription().trim()
        );

        seller.setStatus(SellerStatus.PENDING);

        Seller savedSeller = sellerRepository.save(seller);

        return sellerMapper.toDto(savedSeller);
    }

    // CUSTOMER / SELLER: Retrieve logged-in user's application
    @Transactional(readOnly = true)
    public SellerResponseDto getMyApplication(UUID userId) {

        Seller seller = sellerRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "You have not submitted a seller application."
                ));

        return sellerMapper.toDto(seller);
    }

    // ADMIN: View all seller applications
    @Transactional(readOnly = true)
    public List<SellerResponseDto> getAllApplications() {

        return sellerRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(sellerMapper::toDto)
                .toList();
    }

    // ADMIN: View applications by status
    @Transactional(readOnly = true)
    public List<SellerResponseDto> getApplicationsByStatus(
            SellerStatus status) {

        return sellerRepository
                .findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(sellerMapper::toDto)
                .toList();
    }

    // ADMIN: Approve or reject an application
    @Transactional
    public SellerResponseDto reviewApplication(
            UUID sellerId,
            UUID adminId,
            SellerReviewRequestDto request) {

        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Seller application not found."
                ));

        if (seller.getStatus() != SellerStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This application has already been reviewed."
            );
        }

        User admin = userService.findById(adminId);

        seller.setReviewedBy(admin);
        seller.setReviewedAt(Instant.now());

        if (request.decision() == SellerReviewDecision.APPROVE) {

            // 1. Approve seller application
            seller.setStatus(SellerStatus.APPROVED);
            seller.setRejectionReason(null);

            // 2. Assign SELLER role without removing CUSTOMER role
            userService.assignRole(
                    seller.getUser().getId(),
                    "SELLER"
            );

        } else {

            if (request.rejectionReason() == null
                    || request.rejectionReason().isBlank()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A rejection reason is required."
                );
            }

            seller.setStatus(SellerStatus.REJECTED);

            seller.setRejectionReason(
                    request.rejectionReason().trim()
            );
        }

        // 3. Save reviewed application
        Seller updatedSeller = sellerRepository.save(seller);

        return sellerMapper.toDto(updatedSeller);
    }
}