package com.bitsbids.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class TransactionResponse {

    private UUID transactionId;
    private UUID listingId;
    private Long amount;
    private String type; // BOUGHT or SOLD
    private LocalDateTime completedAt;

    public TransactionResponse() {}

    public TransactionResponse(UUID transactionId, UUID listingId, Long amount, String type, LocalDateTime completedAt) {
        this.transactionId = transactionId;
        this.listingId = listingId;
        this.amount = amount;
        this.type = type;
        this.completedAt = completedAt;
    }

    public UUID getTransactionId() { return transactionId; }
    public void setTransactionId(UUID transactionId) { this.transactionId = transactionId; }

    public UUID getListingId() { return listingId; }
    public void setListingId(UUID listingId) { this.listingId = listingId; }

    public Long getAmount() { return amount; }
    public void setAmount(Long amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
