package com.stockexchange.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Represents a trading order in the exchange.
 * This is the core domain model for orders.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    // Unique order identifier
    private UUID orderId;

    // Client order ID (from the client system)
    private String clientOrderId;

    // Product/Symbol identifier
    private int productId;
    private String symbol;

    // User and account information
    private long userId;
    private long accountId;
    private String broker;

    // Order details
    private Side side;
    private OrderType orderType;
    private long price;  // Price in smallest currency unit (e.g., cents)
    private long quantity;
    private long filledQuantity;
    private long remainingQuantity;

    // Order state
    private OrderStatus status;
    private TimeInForce timeInForce;

    // Sequencing
    private long sequenceId;

    // Timestamps (epoch milliseconds)
    private long entryTime;      // When order entered the system
    private long transactionTime; // When order was last updated

    /**
     * Calculate leaves quantity (remaining unfilled quantity)
     */
    public long getLeavesQuantity() {
        return quantity - filledQuantity;
    }

    /**
     * Check if order is fully filled
     */
    public boolean isFilled() {
        return filledQuantity >= quantity;
    }

    /**
     * Check if order can be matched
     */
    public boolean isMatchable() {
        return status == OrderStatus.NEW || status == OrderStatus.PARTIALLY_FILLED;
    }

    /**
     * Update filled quantity
     */
    public void addFill(long fillQuantity) {
        this.filledQuantity += fillQuantity;
        this.remainingQuantity = quantity - filledQuantity;

        if (isFilled()) {
            this.status = OrderStatus.FILLED;
        } else if (filledQuantity > 0) {
            this.status = OrderStatus.PARTIALLY_FILLED;
        }
    }
}
