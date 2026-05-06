package com.bitsbids.services;

import com.bitsbids.models.Wallet;
import com.bitsbids.models.WalletHold;
import com.bitsbids.models.enums.WalletHoldStatus;
import com.bitsbids.repositories.BidRepository;
import com.bitsbids.repositories.WalletHoldRepository;
import com.bitsbids.repositories.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletHoldRepository walletHoldRepository;
    private final BidRepository bidRepository;

    public WalletService(WalletRepository walletRepository,
                         WalletHoldRepository walletHoldRepository,
                         BidRepository bidRepository) {
        this.walletRepository = walletRepository;
        this.walletHoldRepository = walletHoldRepository;
        this.bidRepository = bidRepository;
    }

    public Wallet getWalletByUserId(UUID userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Wallet not found for user: " + userId));
    }

    public Long getAvailableBalance(UUID userId) {
        Wallet wallet = getWalletByUserId(userId);
        List<WalletHold> activeHolds = walletHoldRepository
                .findByWalletIdAndStatus(wallet.getId(), WalletHoldStatus.ACTIVE);
        long totalHeld = activeHolds.stream()
                .mapToLong(WalletHold::getAmount)
                .sum();
        return wallet.getBalance() - totalHeld;
    }

    @Transactional
    public WalletHold placeHold(UUID walletId, UUID bidId, Long amount) {
        Wallet wallet = walletRepository.findByIdForUpdate(walletId)
                .orElseThrow(() -> new RuntimeException("Wallet not found: " + walletId));

        // Calculate available balance = current balance minus active holds
        List<WalletHold> activeHolds = walletHoldRepository
                .findByWalletIdAndStatus(walletId, WalletHoldStatus.ACTIVE);
        long totalHeld = activeHolds.stream()
                .mapToLong(WalletHold::getAmount)
                .sum();
        long availableBalance = wallet.getBalance() - totalHeld;

        if (availableBalance < amount) {
            throw new IllegalStateException("Insufficient BITScoin balance");
        }

        // Deduct from wallet balance
        wallet.setBalance(wallet.getBalance() - amount);
        walletRepository.save(wallet);

        // Create the hold
        WalletHold hold = new WalletHold();
        hold.setWallet(wallet);
        hold.setBid(bidRepository.findById(bidId)
                .orElseThrow(() -> new RuntimeException("Bid not found: " + bidId)));
        hold.setAmount(amount);
        hold.setStatus(WalletHoldStatus.ACTIVE);

        return walletHoldRepository.save(hold);
    }

    @Transactional
    public void releaseHold(UUID holdId) {
        WalletHold hold = walletHoldRepository.findById(holdId)
                .orElseThrow(() -> new RuntimeException("Hold not found: " + holdId));

        if (hold.getStatus() != WalletHoldStatus.ACTIVE) {
            throw new IllegalStateException("Hold is not active, cannot release");
        }

        // Lock the wallet for update
        Wallet wallet = walletRepository.findByIdForUpdate(hold.getWallet().getId())
                .orElseThrow(() -> new RuntimeException("Wallet not found"));

        // Add held amount back to wallet balance
        wallet.setBalance(wallet.getBalance() + hold.getAmount());
        walletRepository.save(wallet);

        hold.setStatus(WalletHoldStatus.RELEASED);
        walletHoldRepository.save(hold);
    }

    @Transactional
    public void transferHold(UUID holdId, UUID sellerWalletId) {
        WalletHold hold = walletHoldRepository.findById(holdId)
                .orElseThrow(() -> new RuntimeException("Hold not found: " + holdId));

        if (hold.getStatus() != WalletHoldStatus.ACTIVE) {
            throw new IllegalStateException("Hold is not active, cannot transfer");
        }

        // Lock the seller's wallet for update
        Wallet sellerWallet = walletRepository.findByIdForUpdate(sellerWalletId)
                .orElseThrow(() -> new RuntimeException("Seller wallet not found: " + sellerWalletId));

        // Add held amount to seller's wallet
        sellerWallet.setBalance(sellerWallet.getBalance() + hold.getAmount());
        walletRepository.save(sellerWallet);

        // Mark hold as transferred (buyer's balance was already deducted at hold time)
        hold.setStatus(WalletHoldStatus.TRANSFERRED);
        walletHoldRepository.save(hold);
    }
}
