package com.bitsbids.services;

import com.bitsbids.models.ListingAlias;
import com.bitsbids.models.ProductListing;
import com.bitsbids.models.Transaction;
import com.bitsbids.models.User;
import com.bitsbids.models.enums.ListingStatus;
import com.bitsbids.repositories.ListingAliasRepository;
import com.bitsbids.repositories.ProductListingRepository;
import com.bitsbids.repositories.TransactionRepository;
import com.bitsbids.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.UUID;

@Service
public class AnonymityService {

    private final ListingAliasRepository listingAliasRepository;
    private final ProductListingRepository productListingRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    public AnonymityService(
            ListingAliasRepository listingAliasRepository,
            ProductListingRepository productListingRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository) {
        this.listingAliasRepository = listingAliasRepository;
        this.productListingRepository = productListingRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
    }

    /**
     * Generates a deterministic alias for a user on a specific listing.
     * Returns existing alias if already created, otherwise creates and stores a new one.
     */
    @Transactional
    public String getOrCreateAlias(UUID userId, UUID listingId) {
        return listingAliasRepository.findByUserIdAndListingId(userId, listingId)
                .map(ListingAlias::getAlias)
                .orElseGet(() -> createAlias(userId, listingId));
    }

    /**
     * Returns the alias for a user on a listing, or null if not found.
     */
    public String getAlias(UUID userId, UUID listingId) {
        return listingAliasRepository.findByUserIdAndListingId(userId, listingId)
                .map(ListingAlias::getAlias)
                .orElse(null);
    }

    /**
     * For a sold listing, returns the real user details (email, displayAlias)
     * of both the seller and the winning buyer.
     */
    public Map<String, Map<String, String>> revealIdentities(UUID listingId) {
        ProductListing listing = productListingRepository.findById(listingId)
                .orElseThrow(() -> new RuntimeException("Listing not found"));

        if (listing.getStatus() != ListingStatus.SOLD) {
            throw new IllegalStateException("Identities can only be revealed for sold listings");
        }

        User seller = listing.getSeller();

        // Find the transaction for this listing to get the winning buyer
        Transaction transaction = transactionRepository.findByListingId(listingId)
                .orElseThrow(() -> new RuntimeException("Transaction not found for sold listing"));

        User buyer = transaction.getBuyer();

        Map<String, String> sellerDetails = Map.of(
                "email", seller.getBitsEmail(),
                "displayAlias", seller.getDisplayAlias()
        );

        Map<String, String> buyerDetails = Map.of(
                "email", buyer.getBitsEmail(),
                "displayAlias", buyer.getDisplayAlias()
        );

        return Map.of(
                "seller", sellerDetails,
                "buyer", buyerDetails
        );
    }

    /**
     * Checks if the listing status is SOLD (meaning identities are revealed).
     */
    public boolean isIdentityRevealed(UUID listingId) {
        return productListingRepository.findById(listingId)
                .map(listing -> listing.getStatus() == ListingStatus.SOLD)
                .orElse(false);
    }

    /**
     * Generates a deterministic alias: "Anon-" + SHA256(userId + listingId).substring(0, 6)
     */
    static String generateAlias(UUID userId, UUID listingId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String input = userId.toString() + listingId.toString();
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            String hex = bytesToHex(hash);
            return "Anon-" + hex.substring(0, 6);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private String createAlias(UUID userId, UUID listingId) {
        String alias = generateAlias(userId, listingId);

        User user = userRepository.getReferenceById(userId);
        ProductListing listing = productListingRepository.getReferenceById(listingId);

        ListingAlias listingAlias = new ListingAlias();
        listingAlias.setUser(user);
        listingAlias.setListing(listing);
        listingAlias.setAlias(alias);
        listingAliasRepository.save(listingAlias);

        return alias;
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
}
