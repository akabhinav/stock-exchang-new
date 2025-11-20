package com.stockexchange.model;

/**
 * Order status throughout its lifecycle
 */
public enum OrderStatus {
    NEW,           // Order received and validated
    PARTIALLY_FILLED,  // Some quantity filled
    FILLED,        // Completely filled
    CANCELLED,     // Cancelled by user
    REJECTED       // Rejected due to validation or risk check
}
