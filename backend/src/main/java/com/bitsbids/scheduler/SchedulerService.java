package com.bitsbids.scheduler;

import com.bitsbids.models.Bid;
import com.bitsbids.models.ProductListing;
import com.bitsbids.models.WalletHold;
import com.bitsbids.models.enums.BidStatus;
import com.bitsbids.models.enums.ListingStatus;
import com.bitsbids.repositories.BidRepository;
import com.bitsbids.repositories.ProductListingRepository;
import com.bitsbids.repositories.WalletHoldRepository;
import com.bitsbids.services.WalletService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class SchedulerService {

    private static final Logger log = LoggerFactory.getLogger(SchedulerService.class);

    private static final long EXPIRED_LISTINGS_LOCK_ID = 1001L;
    private static final long SELLER_TIMEOUT_LOCK_ID = 1002L;

    @PersistenceContext
    private EntityManager entityManager;

    private final ProductListingRepository productListingRepository;
    private final BidRepository bidRepository;
    private final WalletHoldRepository walletHoldRepository;
    private final WalletService walletService;

    public SchedulerService(ProductListingRepository productListingRepository,
                            BidRepository bidRepository,
                            WalletHoldRepository walletHoldRepository,
                            WalletService walletService) {
        this.productListingRepository = productListingRepository;
        this.bidRepository = bidRepository;
        this.walletHoldRepository = walletHoldRepository;
        this.walletService = walletService;
    }

    /**
     * Attempts to acquire a PostgreSQL advisory lock.
     * Returns true if the lock was acquired, false otherwise.
     */
    private boolean tryAcquireAdvisoryLock(long lockId) {
        Boolean acquired = (Boolean) entityManager
                .createNativeQuery("SELECT pg_try_advisory_lock(:lockId)")
                .setParameter("lockId", lockId)
                .getSingleResult();
        return Boolean.TRUE.equals(acquired);
    }

    /**
     * Releases a PostgreSQL advisory lock.
     */
    private void releaseAdvisoryLock(long lockId) {
        entityManager
                .createNativeQuery("SELECT pg_advisory_unlock(:lockId)")
                .setParameter("lockId", lockId)
                .getSingleResult();
    }

    /**
     * Polls every 60 seconds for ACTIVE listings whose bidding deadline has passed.
     * - If the listing has bids: marks the highest bid as WINNING and the listing as CLOSED.
     * - If the listing has no bids: marks the listing as EXPIRED.
     */
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void processExpiredListings() {
        if (!tryAcquireAdvisoryLock(EXPIRED_LISTINGS_LOCK_ID)) {
            log.debug("Could not acquire advisory lock for expired listings processing; skipping.");
            return;
        }

        try {
            LocalDateTime now = LocalDateTime.now();
            List<ProductListing> expiredListings = productListingRepository
                    .findByStatusAndBiddingDeadlineBefore(ListingStatus.ACTIVE, now);

            for (ProductListing listing : expiredListings) {
                processExpiredListing(listing);
            }

            if (!expiredListings.isEmpty()) {
                log.info("Processed {} expired listing(s).", expiredListings.size());
            }
        } finally {
            releaseAdvisoryLock(EXPIRED_LISTINGS_LOCK_ID);
        }
    }

    private void processExpiredListing(ProductListing listing) {
        Optional<Bid> highestBid = bidRepository.findFirstByListingIdOrderByAmountDesc(listing.getId());

        if (highestBid.isPresent()) {
            Bid winning = highestBid.get();
            winning.setStatus(BidStatus.WINNING);
            bidRepository.save(winning);

            listing.setStatus(ListingStatus.CLOSED);
            productListingRepository.save(listing);

            log.info("Listing {} closed with winning bid {} (amount: {}).",
                    listing.getId(), winning.getId(), winning.getAmount());
        } else {
            listing.setStatus(ListingStatus.EXPIRED);
            productListingRepository.save(listing);

            log.info("Listing {} expired with no bids.", listing.getId());
        }
    }

    /**
     * Polls every hour for CLOSED listings where the deadline was more than 72 hours ago
     * and the seller hasn't responded (winning bid still in WINNING status).
     * Releases the wallet hold and marks the bid as EXPIRED and listing as UNSOLD.
     */
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void processSellerTimeouts() {
        if (!tryAcquireAdvisoryLock(SELLER_TIMEOUT_LOCK_ID)) {
            log.debug("Could not acquire advisory lock for seller timeout processing; skipping.");
            return;
        }

        try {
            LocalDateTime threshold = LocalDateTime.now().minusHours(72);
            List<ProductListing> timedOutListings = productListingRepository
                    .findByStatusAndBiddingDeadlineBefore(ListingStatus.CLOSED, threshold);

            for (ProductListing listing : timedOutListings) {
                processSellerTimeout(listing);
            }

            if (!timedOutListings.isEmpty()) {
                log.info("Processed {} seller timeout(s).", timedOutListings.size());
            }
        } finally {
            releaseAdvisoryLock(SELLER_TIMEOUT_LOCK_ID);
        }
    }

    private void processSellerTimeout(ProductListing listing) {
        List<Bid> winningBids = bidRepository.findByListingIdAndStatus(listing.getId(), BidStatus.WINNING);

        if (winningBids.isEmpty()) {
            return;
        }

        Bid winningBid = winningBids.get(0);

        // Release the wallet hold for the winning bid
        Optional<WalletHold> hold = walletHoldRepository.findByBidId(winningBid.getId());
        hold.ifPresent(h -> walletService.releaseHold(h.getId()));

        // Mark bid as EXPIRED
        winningBid.setStatus(BidStatus.EXPIRED);
        bidRepository.save(winningBid);

        // Mark listing as UNSOLD
        listing.setStatus(ListingStatus.UNSOLD);
        productListingRepository.save(listing);

        log.info("Listing {} marked as UNSOLD due to seller timeout. Bid {} expired.",
                listing.getId(), winningBid.getId());
    }
}
