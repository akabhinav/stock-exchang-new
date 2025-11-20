package com.stockexchange.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Represents a trade execution (fill).
 * Each matched trade generates two executions - one for buy side and one for sell side.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Execution {

    // Unique execution identifier
    private UUID executionId;

    // Reference to the order
    private UUID orderId;

    // Order details (denormalized for reporting)
    private int productId;
    private String symbol;
    private Side side;
    private OrderType orderType;

    // Execution details
    private long price;      // Execution price
    private long quantity;   // Filled quantity

    // User and account information
    private long userId;
    private long accountId;
    private String broker;

    // Fee information
    private Currency feeCurrency;
    private long feeRate;    // Fee rate in basis points (1/10000)
    private long feeAmount;

    // Sequencing
    private long sequenceId;

    // Timestamp (epoch milliseconds)
    private long executionTime;

    /**
     * Calculate fee amount based on execution value and fee rate
     */
    public long calculateFee() {
        long executionValue = price * quantity;
        return (executionValue * feeRate) / 10000;
    }
}
