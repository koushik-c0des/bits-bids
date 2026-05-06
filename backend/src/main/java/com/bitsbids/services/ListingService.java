package com.bitsbids.services;

import com.bitsbids.dto.CreateListingRequest;
import com.bitsbids.dto.UpdateListingRequest;
import com.bitsbids.models.ProductListing;
import com.bitsbids.models.User;
import com.bitsbids.models.enums.ListingStatus;
import com.bitsbids.repositories.BidRepository;
import com.bitsbids.repositories.ProductListingRepository;
import com.bitsbids.repositories.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ListingService {

    private static final long MIN_DEADLINE_HOURS = 1;
    private static final long MAX_DEADLINE_DAYS = 30;

    private final ProductListingRepository productListingRepository;
    private final UserRepository userRepository;
    private final BidRepository bidRepository;

    public ListingService(ProductListingRepository productListingRepository,
                          UserRepository userRepository,
                          BidRepository bidRepository) {
        this.productListingRepository = productListingRepository;
        this.userRepository = userRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional
    public ProductListing createListing(UUID sellerId, CreateListingRequest request) {
        validateDeadline(request.getBiddingDeadline());

        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new RuntimeException("User not found: " + sellerId));

        ProductListing listing = new ProductListing();
        listing.setSeller(seller);
        listing.setTitle(request.getTitle());
        listing.setCategory(request.getCategory());
        listing.setDescription(request.getDescription());
        listing.setAskingPrice(request.getAskingPrice());
        listing.setBiddingDeadline(request.getBiddingDeadline());
        listing.setStatus(ListingStatus.ACTIVE);

        return productListingRepository.save(listing);
    }

    public ProductListing getListingById(UUID listingId) {
        return productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found: " + listingId));
    }

    @Transactional
    public ProductListing updateListing(UUID listingId, UUID userId, UpdateListingRequest request) {
        ProductListing listing = getListingById(listingId);

        if (!listing.getSeller().getId().equals(userId)) {
            throw new IllegalStateException("Only the seller can update this listing");
        }

        if (bidRepository.countByListingId(listingId) > 0) {
            throw new IllegalStateException("Cannot update listing with existing bids");
        }

        if (request.getTitle() != null) listing.setTitle(request.getTitle());
        if (request.getCategory() != null) listing.setCategory(request.getCategory());
        if (request.getDescription() != null) listing.setDescription(request.getDescription());
        if (request.getAskingPrice() != null) listing.setAskingPrice(request.getAskingPrice());
        if (request.getBiddingDeadline() != null) {
            validateDeadline(request.getBiddingDeadline());
            listing.setBiddingDeadline(request.getBiddingDeadline());
        }

        return productListingRepository.save(listing);
    }

    @Transactional
    public void deleteListing(UUID listingId, UUID userId) {
        ProductListing listing = getListingById(listingId);

        if (!listing.getSeller().getId().equals(userId)) {
            throw new IllegalStateException("Only the seller can delete this listing");
        }

        if (bidRepository.countByListingId(listingId) > 0) {
            throw new IllegalStateException("Cannot delete listing with existing bids");
        }

        productListingRepository.delete(listing);
    }

    public Page<ProductListing> getListingsByStatus(ListingStatus status, Pageable pageable) {
        return productListingRepository.findByStatus(status, pageable);
    }

    public Page<ProductListing> getListingsByCategory(String category, ListingStatus status, Pageable pageable) {
        return productListingRepository.findByCategoryAndStatus(category, status, pageable);
    }

    private void validateDeadline(LocalDateTime deadline) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime minDeadline = now.plusHours(MIN_DEADLINE_HOURS);
        LocalDateTime maxDeadline = now.plusDays(MAX_DEADLINE_DAYS);

        if (deadline.isBefore(minDeadline)) {
            throw new IllegalArgumentException("Bidding deadline must be at least 1 hour in the future");
        }
        if (deadline.isAfter(maxDeadline)) {
            throw new IllegalArgumentException("Bidding deadline must be within 30 days");
        }
    }
}
