package com.bitsbids.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class WalletHoldResponse {

    private UUID holdId;
    private Long amount;
    private String status;
    private UUID bidId;
    private LocalDateTime createdAt;

    public WalletHoldResponse() {}

    public WalletHoldResponse(UUID holdId, Long amount, String status, UUID bidId, LocalDateTime createdAt) {
        this.holdId = holdId;
        this.amount = amount;
        this.status = status;
        this.bidId = bidId;
        this.createdAt = createdAt;
    }

    public UUID getHoldId() { return holdId; }
    public void setHoldId(UUID holdId) { this.holdId = holdId; }

    public Long getAmount() { return amount; }
    public void setAmount(Long amount) { this.amount = amount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public UUID getBidId() { return bidId; }
    public void setBidId(UUID bidId) { this.bidId = bidId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
