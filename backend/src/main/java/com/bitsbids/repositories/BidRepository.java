package com.bitsbids.repositories;

import com.bitsbids.models.Bid;
import com.bitsbids.models.enums.BidStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BidRepository extends JpaRepository<Bid, UUID> {

    List<Bid> findByListingIdOrderByAmountDesc(UUID listingId);

    Optional<Bid> findFirstByListingIdOrderByAmountDesc(UUID listingId);

    List<Bid> findByBuyerIdAndStatus(UUID buyerId, BidStatus status);

    List<Bid> findByListingIdAndStatus(UUID listingId, BidStatus status);

    long countByListingId(UUID listingId);
}
