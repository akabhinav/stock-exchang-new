package com.stockexchange.model;

/**
 * Time in force specifies how long the order remains active
 */
public enum TimeInForce {
    GTC,  // Good Till Cancel
    IOC,  // Immediate or Cancel
    FOK,  // Fill or Kill
    DAY   // Day order
}
