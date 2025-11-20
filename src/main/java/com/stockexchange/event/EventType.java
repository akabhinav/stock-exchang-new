package com.stockexchange.event;

/**
 * Types of events in the exchange system
 */
public enum EventType {
    // Order events
    NEW_ORDER,
    CANCEL_ORDER,
    ORDER_ACCEPTED,
    ORDER_REJECTED,
    ORDER_CANCELLED,

    // Execution events
    ORDER_FILLED,
    ORDER_PARTIALLY_FILLED,

    // Risk events
    RISK_CHECK_PASSED,
    RISK_CHECK_FAILED,

    // Wallet events
    FUNDS_RESERVED,
    FUNDS_RELEASED
}
