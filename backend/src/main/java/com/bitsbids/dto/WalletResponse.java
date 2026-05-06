package com.bitsbids.dto;

import java.util.List;

public class WalletResponse {

    private Long balance;
    private Long availableBalance;
    private List<WalletHoldResponse> holds;

    public WalletResponse() {}

    public WalletResponse(Long balance, Long availableBalance, List<WalletHoldResponse> holds) {
        this.balance = balance;
        this.availableBalance = availableBalance;
        this.holds = holds;
    }

    public Long getBalance() { return balance; }
    public void setBalance(Long balance) { this.balance = balance; }

    public Long getAvailableBalance() { return availableBalance; }
    public void setAvailableBalance(Long availableBalance) { this.availableBalance = availableBalance; }

    public List<WalletHoldResponse> getHolds() { return holds; }
    public void setHolds(List<WalletHoldResponse> holds) { this.holds = holds; }
}
