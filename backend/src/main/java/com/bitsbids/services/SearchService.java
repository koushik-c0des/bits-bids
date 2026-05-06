package com.bitsbids.services;

import com.bitsbids.models.ProductListing;
import com.bitsbids.models.enums.ListingStatus;
import com.bitsbids.repositories.ProductListingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class SearchService {

    private final ProductListingRepository productListingRepository;

    public SearchService(ProductListingRepository productListingRepository) {
        this.productListingRepository = productListingRepository;
    }

    public Page<ProductListing> search(String query, String category, Pageable pageable) {
        boolean hasQuery = query != null && !query.isBlank();
        boolean hasCategory = category != null && !category.isBlank();

        if (hasQuery && hasCategory) {
            return productListingRepository.searchByQueryAndCategory(query, category, pageable);
        } else if (hasQuery) {
            return productListingRepository.searchByQuery(query, pageable);
        } else if (hasCategory) {
            return productListingRepository.findByCategoryAndStatus(category, ListingStatus.ACTIVE, pageable);
        } else {
            return productListingRepository.findByStatus(ListingStatus.ACTIVE, pageable);
        }
    }
}
