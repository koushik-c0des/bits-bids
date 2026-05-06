package com.bitsbids.controllers;

import com.bitsbids.dto.CreateListingRequest;
import com.bitsbids.dto.ListingResponse;
import com.bitsbids.dto.UpdateListingRequest;
import com.bitsbids.models.Bid;
import com.bitsbids.models.Media;
import com.bitsbids.models.ProductListing;
import com.bitsbids.repositories.BidRepository;
import com.bitsbids.services.AnonymityService;
import com.bitsbids.services.ListingService;
import com.bitsbids.services.MediaService;
import com.bitsbids.services.SearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings")
@Tag(name = "Product Listings", description = "Product listing CRUD and media upload endpoints")
public class ListingController {

    private final ListingService listingService;
    private final MediaService mediaService;
    private final AnonymityService anonymityService;
    private final BidRepository bidRepository;
    private final SearchService searchService;

    public ListingController(ListingService listingService,
                             MediaService mediaService,
                             AnonymityService anonymityService,
                             BidRepository bidRepository,
                             SearchService searchService) {
        this.listingService = listingService;
        this.mediaService = mediaService;
        this.anonymityService = anonymityService;
        this.bidRepository = bidRepository;
        this.searchService = searchService;
    }

    @PostMapping
    @Operation(summary = "Create a new product listing")
    public ResponseEntity<ListingResponse> createListing(
            Authentication authentication,
            @RequestBody CreateListingRequest request) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        ProductListing listing = listingService.createListing(userId, request);
        return ResponseEntity.ok(toResponse(listing));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get listing detail by ID (anonymized)")
    public ResponseEntity<ListingResponse> getListing(@PathVariable UUID id) {
        ProductListing listing = listingService.getListingById(id);
        return ResponseEntity.ok(toResponse(listing));
    }

    @GetMapping
    @Operation(summary = "Search and browse listings with query, category, and pagination")
    public ResponseEntity<Page<ListingResponse>> getListings(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ProductListing> listings = searchService.search(query, category, pageable);
        Page<ListingResponse> responsePage = listings.map(this::toResponse);
        return ResponseEntity.ok(responsePage);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a listing (seller only, before any bids)")
    public ResponseEntity<ListingResponse> updateListing(
            @PathVariable UUID id,
            Authentication authentication,
            @RequestBody UpdateListingRequest request) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        ProductListing listing = listingService.updateListing(id, userId, request);
        return ResponseEntity.ok(toResponse(listing));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a listing (seller only, before any bids)")
    public ResponseEntity<Void> deleteListing(
            @PathVariable UUID id,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        listingService.deleteListing(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/media")
    @Operation(summary = "Upload images or video for a listing")
    public ResponseEntity<List<String>> uploadMedia(
            @PathVariable UUID id,
            @RequestParam("files") List<MultipartFile> files,
            Authentication authentication) {
        // Verify listing exists and user owns it
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        ProductListing listing = listingService.getListingById(id);
        if (!listing.getSeller().getId().equals(userId)) {
            return ResponseEntity.status(403).build();
        }

        List<String> mediaIds = new ArrayList<>();
        for (MultipartFile file : files) {
            String contentType = file.getContentType();
            Media media;
            if (contentType != null && contentType.startsWith("video/")) {
                media = mediaService.validateAndStoreVideo(file, id);
            } else {
                media = mediaService.validateAndStoreImage(file, id);
            }
            mediaIds.add(media.getId().toString());
        }

        return ResponseEntity.ok(mediaIds);
    }

    private ListingResponse toResponse(ProductListing listing) {
        ListingResponse response = new ListingResponse();
        response.setId(listing.getId());
        response.setTitle(listing.getTitle());
        response.setCategory(listing.getCategory());
        response.setDescription(listing.getDescription());
        response.setAskingPrice(listing.getAskingPrice());
        response.setBiddingDeadline(listing.getBiddingDeadline());
        response.setStatus(listing.getStatus().name());
        response.setCreatedAt(listing.getCreatedAt());

        // Anonymized seller alias
        String sellerAlias = anonymityService.getOrCreateAlias(
                listing.getSeller().getId(), listing.getId());
        response.setSellerAlias(sellerAlias);

        // Bid info
        long bidCount = bidRepository.countByListingId(listing.getId());
        response.setBidCount(bidCount);

        bidRepository.findFirstByListingIdOrderByAmountDesc(listing.getId())
                .ifPresent(bid -> response.setHighestBid(bid.getAmount()));

        // Media URLs
        List<Media> mediaList = mediaService.getMediaForListing(listing.getId());
        List<String> mediaUrls = mediaList.stream()
                .map(m -> "/api/media/" + m.getId())
                .toList();
        response.setMediaUrls(mediaUrls);

        return response;
    }
}
