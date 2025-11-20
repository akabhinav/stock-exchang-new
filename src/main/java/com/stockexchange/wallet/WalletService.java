package com.stockexchange.wallet;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wallet Service manages user funds and reserves.
 * In production, this would integrate with a real wallet/account system.
 */
@Slf4j
@Service
public class WalletService {

    // User balances (userId -> balance)
    private final Map<Long, Long> balances;

    // Reserved funds (userId -> reserved amount)
    private final Map<Long, Long> reservedFunds;

    public WalletService() {
        this.balances = new ConcurrentHashMap<>();
        this.reservedFunds = new ConcurrentHashMap<>();

        // Initialize some test balances
        initializeTestBalances();
    }

    /**
     * Initialize test balances for development
     */
    private void initializeTestBalances() {
        // Give users initial balance of $100,000
        for (long userId = 1; userId <= 100; userId++) {
            balances.put(userId, 10_000_000L); // $100,000 in cents
        }
        log.info("Initialized test balances for 100 users");
    }

    /**
     * Get available balance (total balance - reserved)
     */
    public long getAvailableBalance(long userId) {
        long balance = balances.getOrDefault(userId, 0L);
        long reserved = reservedFunds.getOrDefault(userId, 0L);
        return balance - reserved;
    }

    /**
     * Get total balance
     */
    public long getBalance(long userId) {
        return balances.getOrDefault(userId, 0L);
    }

    /**
     * Get reserved funds
     */
    public long getReservedFunds(long userId) {
        return reservedFunds.getOrDefault(userId, 0L);
    }

    /**
     * Reserve funds for an order
     */
    public synchronized boolean reserveFunds(long userId, long amount) {
        long availableBalance = getAvailableBalance(userId);

        if (availableBalance < amount) {
            log.warn("Insufficient funds for user {}: available={}, required={}",
                    userId, availableBalance, amount);
            return false;
        }

        // Reserve the funds
        long currentReserved = reservedFunds.getOrDefault(userId, 0L);
        reservedFunds.put(userId, currentReserved + amount);

        log.debug("Reserved {} for user {}, total reserved: {}",
                amount, userId, currentReserved + amount);
        return true;
    }

    /**
     * Release reserved funds
     */
    public synchronized void releaseFunds(long userId, long amount) {
        long currentReserved = reservedFunds.getOrDefault(userId, 0L);
        long newReserved = Math.max(0, currentReserved - amount);
        reservedFunds.put(userId, newReserved);

        log.debug("Released {} for user {}, total reserved: {}",
                amount, userId, newReserved);
    }

    /**
     * Debit funds (when order is filled)
     */
    public synchronized boolean debitFunds(long userId, long amount) {
        long balance = balances.getOrDefault(userId, 0L);

        if (balance < amount) {
            log.warn("Insufficient balance for user {}: balance={}, required={}",
                    userId, balance, amount);
            return false;
        }

        balances.put(userId, balance - amount);

        // Also release from reserved
        releaseFunds(userId, amount);

        log.debug("Debited {} from user {}, new balance: {}",
                amount, userId, balance - amount);
        return true;
    }

    /**
     * Credit funds (when receiving funds)
     */
    public synchronized void creditFunds(long userId, long amount) {
        long balance = balances.getOrDefault(userId, 0L);
        balances.put(userId, balance + amount);

        log.debug("Credited {} to user {}, new balance: {}",
                amount, userId, balance + amount);
    }

    /**
     * Deposit funds (for testing/setup)
     */
    public void deposit(long userId, long amount) {
        creditFunds(userId, amount);
    }
}
