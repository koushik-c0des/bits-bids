package com.bitsbids.controllers;

import com.bitsbids.dto.TransactionResponse;
import com.bitsbids.dto.WalletHoldResponse;
import com.bitsbids.dto.WalletResponse;
import com.bitsbids.models.Transaction;
import com.bitsbids.models.User;
import com.bitsbids.models.Wallet;
import com.bitsbids.models.WalletHold;
import com.bitsbids.models.enums.BidStatus;
import com.bitsbids.models.enums.ListingStatus;
import com.bitsbids.models.enums.WalletHoldStatus;
import com.bitsbids.repositories.BidRepository;
import com.bitsbids.repositories.ProductListingRepository;
import com.bitsbids.repositories.TransactionRepository;
import com.bitsbids.repositories.WalletHoldRepository;
import com.bitsbids.services.UserService;
import com.bitsbids.services.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users & Wallets", description = "User profile and wallet management endpoints")
public class UserController {

    private final UserService userService;
    private final WalletService walletService;
    private final WalletHoldRepository walletHoldRepository;
    private final ProductListingRepository productListingRepository;
    private final BidRepository bidRepository;
    private final TransactionRepository transactionRepository;

    public UserController(UserService userService,
                          WalletService walletService,
                          WalletHoldRepository walletHoldRepository,
                          ProductListingRepository productListingRepository,
                          BidRepository bidRepository,
                          TransactionRepository transactionRepository) {
        this.userService = userService;
        this.walletService = walletService;
        this.walletHoldRepository = walletHoldRepository;
        this.productListingRepository = productListingRepository;
        this.bidRepository = bidRepository;
        this.transactionRepository = transactionRepository;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get current user profile with wallet balance and activity counts")
    public ResponseEntity<Map<String, Object>> getProfile(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        User user = userService.getUserProfile(userId);
        Wallet wallet = walletService.getWalletByUserId(userId);

        long activeListingsCount = productListingRepository
                .findBySellerIdAndStatus(userId, ListingStatus.ACTIVE).size();
        long activeBidsCount = bidRepository
                .findByBuyerIdAndStatus(userId, BidStatus.ACTIVE).size();

        Map<String, Object> profile = Map.of(
                "id", user.getId(),
                "displayAlias", user.getDisplayAlias(),
                "email", user.getBitsEmail(),
                "walletBalance", wallet.getBalance(),
                "activeListingsCount", activeListingsCount,
                "activeBidsCount", activeBidsCount
        );

        return ResponseEntity.ok(profile);
    }

    @GetMapping("/wallet")
    @Operation(summary = "Get wallet balance and active holds")
    public ResponseEntity<WalletResponse> getWallet(Authentication authentication) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());
        Wallet wallet = walletService.getWalletByUserId(userId);
        Long availableBalance = walletService.getAvailableBalance(userId);

        List<WalletHold> activeHolds = walletHoldRepository
                .findByWalletIdAndStatus(wallet.getId(), WalletHoldStatus.ACTIVE);

        List<WalletHoldResponse> holdResponses = activeHolds.stream()
                .map(h -> new WalletHoldResponse(
                        h.getId(),
                        h.getAmount(),
                        h.getStatus().name(),
                        h.getBid() != null ? h.getBid().getId() : null,
                        h.getCreatedAt()
                ))
                .toList();

        WalletResponse response = new WalletResponse(
                wallet.getBalance(),
                availableBalance,
                holdResponses
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/transactions")
    @Operation(summary = "Get paginated transaction history")
    public ResponseEntity<Page<TransactionResponse>> getTransactions(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        UUID userId = UUID.fromString(authentication.getPrincipal().toString());

        Page<Transaction> transactions = transactionRepository
                .findByBuyerIdOrSellerId(userId, userId,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "completedAt")));

        Page<TransactionResponse> responsePage = transactions.map(t -> {
            String type = t.getBuyer().getId().equals(userId) ? "BOUGHT" : "SOLD";
            return new TransactionResponse(
                    t.getId(),
                    t.getListing().getId(),
                    t.getAmount(),
                    type,
                    t.getCompletedAt()
            );
        });

        return ResponseEntity.ok(responsePage);
    }
}
