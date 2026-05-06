package com.bitsbids.dto;

import java.util.UUID;

public class UserProfileResponse {

    private UUID id;
    private String displayAlias;
    private String email;
    private Long walletBalance;

    public UserProfileResponse() {}

    public UserProfileResponse(UUID id, String displayAlias, String email, Long walletBalance) {
        this.id = id;
        this.displayAlias = displayAlias;
        this.email = email;
        this.walletBalance = walletBalance;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getDisplayAlias() { return displayAlias; }
    public void setDisplayAlias(String displayAlias) { this.displayAlias = displayAlias; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getWalletBalance() { return walletBalance; }
    public void setWalletBalance(Long walletBalance) { this.walletBalance = walletBalance; }
}
