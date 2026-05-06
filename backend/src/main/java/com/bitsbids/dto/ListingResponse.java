package com.bitsbids.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class ListingResponse {

    private UUID id;
    private String title;
    private String category;
    private String description;
    private Long askingPrice;
    private LocalDateTime biddingDeadline;
    private String status;
    private String sellerAlias;
    private Long highestBid;
    private long bidCount;
    private List<String> mediaUrls;
    private LocalDateTime createdAt;

    public ListingResponse() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getAskingPrice() { return askingPrice; }
    public void setAskingPrice(Long askingPrice) { this.askingPrice = askingPrice; }

    public LocalDateTime getBiddingDeadline() { return biddingDeadline; }
    public void setBiddingDeadline(LocalDateTime biddingDeadline) { this.biddingDeadline = biddingDeadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSellerAlias() { return sellerAlias; }
    public void setSellerAlias(String sellerAlias) { this.sellerAlias = sellerAlias; }

    public Long getHighestBid() { return highestBid; }
    public void setHighestBid(Long highestBid) { this.highestBid = highestBid; }

    public long getBidCount() { return bidCount; }
    public void setBidCount(long bidCount) { this.bidCount = bidCount; }

    public List<String> getMediaUrls() { return mediaUrls; }
    public void setMediaUrls(List<String> mediaUrls) { this.mediaUrls = mediaUrls; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
