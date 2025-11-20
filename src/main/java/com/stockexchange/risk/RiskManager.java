package com.stockexchange.risk;

import com.stockexchange.model.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Risk Manager performs risk checks on orders.
 * Implements simple risk rules like daily trading limits.
 */
@Slf4j
@Service
public class RiskManager {

    // Maximum shares per symbol per user per day
    private static final long MAX_SHARES_PER_SYMBOL_PER_DAY = 1_000_000L;

    // Maximum order value
    private static final long MAX_ORDER_VALUE = 10_000_000L; // $100,000 in cents

    // Track daily trading volume per user per symbol
    // Key: userId-symbol, Value: total quantity traded today
    private final Map<String, Long> dailyTradingVolume;

    public RiskManager() {
        this.dailyTradingVolume = new ConcurrentHashMap<>();
    }

    /**
     * Check if order passes risk checks
     */
    public boolean checkRisk(Order order) {
        // Check order value
        if (!checkOrderValue(order)) {
            log.warn("Order {} rejected: exceeds max order value", order.getOrderId());
            return false;
        }

        // Check daily trading limit
        if (!checkDailyTradingLimit(order)) {
            log.warn("Order {} rejected: exceeds daily trading limit", order.getOrderId());
            return false;
        }

        // Check price reasonableness (prevent fat finger errors)
        if (!checkPriceReasonableness(order)) {
            log.warn("Order {} rejected: price not reasonable", order.getOrderId());
            return false;
        }

        log.debug("Order {} passed all risk checks", order.getOrderId());
        return true;
    }

    /**
     * Check if order value is within limits
     */
    private boolean checkOrderValue(Order order) {
        long orderValue = order.getPrice() * order.getQuantity();
        return orderValue <= MAX_ORDER_VALUE;
    }

    /**
     * Check daily trading limit
     */
    private boolean checkDailyTradingLimit(Order order) {
        String key = order.getUserId() + "-" + order.getSymbol();
        long currentVolume = dailyTradingVolume.getOrDefault(key, 0L);
        long newVolume = currentVolume + order.getQuantity();

        if (newVolume > MAX_SHARES_PER_SYMBOL_PER_DAY) {
            return false;
        }

        // Update volume
        dailyTradingVolume.put(key, newVolume);
        return true;
    }

    /**
     * Check if price is reasonable (prevent fat finger errors)
     * In production, this would compare against recent market prices
     */
    private boolean checkPriceReasonableness(Order order) {
        // Simple check: price should be positive and not too high
        return order.getPrice() > 0 && order.getPrice() < 1_000_000L; // Max $10,000 per share
    }

    /**
     * Reset daily limits (called at end of day)
     */
    public void resetDailyLimits() {
        dailyTradingVolume.clear();
        log.info("Daily trading limits reset");
    }

    /**
     * Get remaining daily limit for user and symbol
     */
    public long getRemainingDailyLimit(long userId, String symbol) {
        String key = userId + "-" + symbol;
        long currentVolume = dailyTradingVolume.getOrDefault(key, 0L);
        return MAX_SHARES_PER_SYMBOL_PER_DAY - currentVolume;
    }
}
