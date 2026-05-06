package com.bitsbids.services;

import com.bitsbids.models.*;
import com.bitsbids.models.enums.BidStatus;
import com.bitsbids.models.enums.ListingStatus;
import com.bitsbids.repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class BidService {

    private final BidRepository bidRepository;
    private final ProductListingRepository productListingRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;
    private final WalletHoldRepository walletHoldRepository;
    private final TransactionRepository transactionRepository;

    public BidService(BidRepository bidRepository,
                      ProductListingRepository productListingRepository,
                      UserRepository userRepository,
                      WalletService walletService,
                      WalletHoldRepository walletHoldRepository,
                      TransactionRepository transactionRepository) {
        this.bidRepository = bidRepository;
        this.productListingRepository = productListingRepository;
        this.userRepository = userRepository;
        this.walletService = walletService;
        this.walletHoldRepository = walletHoldRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public Bid placeBid(UUID buyerId, UUID listingId, Long amount) {
        ProductListing listing = productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found: " + listingId));

        // Validate listing is ACTIVE
        if (listing.getStatus() != ListingStatus.ACTIVE) {
            throw new IllegalStateException("Listing is not active");
        }

        // Validate deadline not passed
        if (listing.getBiddingDeadline().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Bidding deadline has passed");
        }

        // Validate buyer is not the seller
        if (listing.getSeller().getId().equals(buyerId)) {
            throw new IllegalStateException("Seller cannot bid on their own listing");
        }

        // Validate amount >= asking price
        if (amount < listing.getAskingPrice()) {
            throw new IllegalArgumentException("Bid amount must be at least the asking price");
        }

        // Validate amount > current highest bid (if any)
        Optional<Bid> currentHighest = bidRepository.findFirstByListingIdOrderByAmountDesc(listingId);
        if (currentHighest.isPresent() && amount <= currentHighest.get().getAmount()) {
            throw new IllegalArgumentException("Bid amount must be greater than the current highest bid");
        }

        // Validate buyer has sufficient available balance
        Long availableBalance = walletService.getAvailableBalance(buyerId);
        if (availableBalance < amount) {
            throw new IllegalStateException("Insufficient BITScoin balance");
        }

        User buyer = userRepository.findById(buyerId)
                .orElseThrow(() -> new RuntimeException("User not found: " + buyerId));

        // Create the bid entity first (needed for wallet hold)
        Bid bid = new Bid();
        bid.setListing(listing);
        bid.setBuyer(buyer);
        bid.setAmount(amount);
        bid.setStatus(BidStatus.ACTIVE);
        bid = bidRepository.save(bid);

        // If there's a previous highest bid, release that hold and mark as OUTBID
        if (currentHighest.isPresent()) {
            Bid previousBid = currentHighest.get();
            WalletHold previousHold = walletHoldRepository.findByBidId(previousBid.getId())
                    .orElse(null);
            if (previousHold != null) {
                walletService.releaseHold(previousHold.getId());
            }
            previousBid.setStatus(BidStatus.OUTBID);
            bidRepository.save(previousBid);
        }

        // Place wallet hold on new bid amount
        Wallet buyerWallet = walletService.getWalletByUserId(buyerId);
        walletService.placeHold(buyerWallet.getId(), bid.getId(), amount);

        return bid;
    }

    @Transactional
    public Transaction acceptBid(UUID listingId, UUID sellerId) {
        ProductListing listing = productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found: " + listingId));

        // Validate listing is CLOSED (deadline passed, has winning bid)
        if (listing.getStatus() != ListingStatus.CLOSED) {
            throw new IllegalStateException("Listing is not closed");
        }

        // Validate seller owns the listing
        if (!listing.getSeller().getId().equals(sellerId)) {
            throw new IllegalStateException("Only the seller can accept bids");
        }

        // Find the WINNING bid
        Bid winningBid = bidRepository.findByListingIdAndStatus(listingId, BidStatus.WINNING)
                .stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No winning bid found for listing: " + listingId));

        // Transfer held BITScoin to seller's wallet
        WalletHold hold = walletHoldRepository.findByBidId(winningBid.getId())
                .orElseThrow(() -> new RuntimeException("No hold found for winning bid"));
        Wallet sellerWallet = walletService.getWalletByUserId(sellerId);
        walletService.transferHold(hold.getId(), sellerWallet.getId());

        // Mark bid as ACCEPTED
        winningBid.setStatus(BidStatus.ACCEPTED);
        bidRepository.save(winningBid);

        // Mark listing as SOLD
        listing.setStatus(ListingStatus.SOLD);
        productListingRepository.save(listing);

        // Create Transaction record
        Transaction transaction = new Transaction();
        transaction.setListing(listing);
        transaction.setBuyer(winningBid.getBuyer());
        transaction.setSeller(listing.getSeller());
        transaction.setBid(winningBid);
        transaction.setAmount(winningBid.getAmount());
        transaction.setCompletedAt(LocalDateTime.now());

        return transactionRepository.save(transaction);
    }

    @Transactional
    public void rejectBid(UUID listingId, UUID sellerId) {
        ProductListing listing = productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found: " + listingId));

        // Validate listing is CLOSED
        if (listing.getStatus() != ListingStatus.CLOSED) {
            throw new IllegalStateException("Listing is not closed");
        }

        // Validate seller owns the listing
        if (!listing.getSeller().getId().equals(sellerId)) {
            throw new IllegalStateException("Only the seller can reject bids");
        }

        // Find the WINNING bid
        Bid winningBid = bidRepository.findByListingIdAndStatus(listingId, BidStatus.WINNING)
                .stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No winning bid found for listing: " + listingId));

        // Release held BITScoin back to buyer
        WalletHold hold = walletHoldRepository.findByBidId(winningBid.getId())
                .orElse(null);
        if (hold != null) {
            walletService.releaseHold(hold.getId());
        }

        // Mark bid as REJECTED
        winningBid.setStatus(BidStatus.REJECTED);
        bidRepository.save(winningBid);

        // Mark listing as UNSOLD
        listing.setStatus(ListingStatus.UNSOLD);
        productListingRepository.save(listing);
    }

    public List<Bid> getBidHistory(UUID listingId) {
        return bidRepository.findByListingIdOrderByAmountDesc(listingId);
    }
}
