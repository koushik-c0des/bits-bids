package com.bitsbids.repositories;

import com.bitsbids.models.WalletHold;
import com.bitsbids.models.enums.WalletHoldStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WalletHoldRepository extends JpaRepository<WalletHold, UUID> {

    List<WalletHold> findByWalletIdAndStatus(UUID walletId, WalletHoldStatus status);

    Optional<WalletHold> findByBidId(UUID bidId);
}
