package com.bitsbids.controllers;

import com.bitsbids.dto.BidResponse;
import com.bitsbids.dto.PlaceBidRequest;
import com.bitsbids.dto.TransactionResponse;
import com.bitsbids.models.Bid;
import com.bitsbids.models.Transaction;
import com.bitsbids.services.AnonymityService;
import com.bitsbids.services.BidService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/listings/{listingId}/bids")
@Tag(name = "Bidding", description = "Bid placement, history, acceptance, and rejection endpoints")
public class BidController {

    private final BidService bidService;
    private final AnonymityService anonymityService;

    public BidController(BidService bidService, AnonymityService anonymityService) {
        this.bidService = bidService;
        this.anonymityService = anonymityService;
    }

    @PostMapping
    @Operation(summary = "Place a bid on a listing")
    public ResponseEntity<BidResponse> placeBid(
            @PathVariable UUID listingId,
            @RequestBody PlaceBidRequest request,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        Bid bid = bidService.placeBid(userId, listingId, request.getAmount());
        return ResponseEntity.ok(toBidResponse(bid, listingId));
    }

    @GetMapping
    @Operation(summary = "Get anonymized bid history for a listing")
    public ResponseEntity<List<BidResponse>> getBidHistory(@PathVariable UUID listingId) {
        List<Bid> bids = bidService.getBidHistory(listingId);
        List<BidResponse> responses = bids.stream()
                .map(bid -> toBidResponse(bid, listingId))
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/accept")
    @Operation(summary = "Seller accepts the winning bid")
    public ResponseEntity<TransactionResponse> acceptBid(
            @PathVariable UUID listingId,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        Transaction transaction = bidService.acceptBid(listingId, userId);
        TransactionResponse response = new TransactionResponse(
                transaction.getId(),
                transaction.getListing().getId(),
                transaction.getAmount(),
                "SOLD",
                transaction.getCompletedAt()
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/reject")
    @Operation(summary = "Seller rejects the winning bid")
    public ResponseEntity<Void> rejectBid(
            @PathVariable UUID listingId,
            Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        bidService.rejectBid(listingId, userId);
        return ResponseEntity.noContent().build();
    }

    private BidResponse toBidResponse(Bid bid, UUID listingId) {
        BidResponse response = new BidResponse();
        response.setBidId(bid.getId());
        response.setAmount(bid.getAmount());
        response.setStatus(bid.getStatus().name());
        response.setBidderAlias(
                anonymityService.getOrCreateAlias(bid.getBuyer().getId(), listingId));
        response.setCreatedAt(bid.getCreatedAt());
        return response;
    }
}
