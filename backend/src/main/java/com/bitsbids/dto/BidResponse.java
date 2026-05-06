package com.bitsbids.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public class BidResponse {

    private UUID bidId;
    private Long amount;
    private String status;
    private String bidderAlias;
    private LocalDateTime createdAt;

    public BidResponse() {}

    public UUID getBidId() { return bidId; }
    public void setBidId(UUID bidId) { this.bidId = bidId; }

    public Long getAmount() { return amount; }
    public void setAmount(Long amount) { this.amount = amount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getBidderAlias() { return bidderAlias; }
    public void setBidderAlias(String bidderAlias) { this.bidderAlias = bidderAlias; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
