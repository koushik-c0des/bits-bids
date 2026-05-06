package com.bitsbids.dto;

import java.time.LocalDateTime;

public class UpdateListingRequest {

    private String title;
    private String category;
    private String description;
    private Long askingPrice;
    private LocalDateTime biddingDeadline;

    public UpdateListingRequest() {}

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
}
