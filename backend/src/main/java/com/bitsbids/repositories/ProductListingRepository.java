package com.bitsbids.repositories;

import com.bitsbids.models.ProductListing;
import com.bitsbids.models.enums.ListingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface ProductListingRepository extends JpaRepository<ProductListing, UUID> {

    List<ProductListing> findBySellerIdAndStatus(UUID sellerId, ListingStatus status);

    List<ProductListing> findByStatusAndBiddingDeadlineBefore(ListingStatus status, LocalDateTime deadline);

    @Query(value = "SELECT * FROM product_listings WHERE status = 'ACTIVE' AND search_vector @@ plainto_tsquery('english', :query) ORDER BY ts_rank(search_vector, plainto_tsquery('english', :query)) DESC",
           countQuery = "SELECT count(*) FROM product_listings WHERE status = 'ACTIVE' AND search_vector @@ plainto_tsquery('english', :query)",
           nativeQuery = true)
    Page<ProductListing> searchByQuery(@Param("query") String query, Pageable pageable);

    @Query(value = "SELECT * FROM product_listings WHERE status = 'ACTIVE' AND category = :category AND search_vector @@ plainto_tsquery('english', :query) ORDER BY ts_rank(search_vector, plainto_tsquery('english', :query)) DESC",
           countQuery = "SELECT count(*) FROM product_listings WHERE status = 'ACTIVE' AND category = :category AND search_vector @@ plainto_tsquery('english', :query)",
           nativeQuery = true)
    Page<ProductListing> searchByQueryAndCategory(@Param("query") String query, @Param("category") String category, Pageable pageable);

    Page<ProductListing> findByStatus(ListingStatus status, Pageable pageable);

    Page<ProductListing> findByCategoryAndStatus(String category, ListingStatus status, Pageable pageable);
}
