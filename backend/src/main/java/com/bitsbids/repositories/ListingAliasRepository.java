package com.bitsbids.repositories;

import com.bitsbids.models.ListingAlias;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ListingAliasRepository extends JpaRepository<ListingAlias, UUID> {

    Optional<ListingAlias> findByUserIdAndListingId(UUID userId, UUID listingId);

    List<ListingAlias> findByListingId(UUID listingId);
}
