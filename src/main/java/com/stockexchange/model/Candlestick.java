package com.stockexchange.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a candlestick chart data point.
 * Contains OHLC (Open, High, Low, Close) data for a time interval.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Candlestick {

    private long openPrice;
    private long closePrice;
    private long highPrice;
    private long lowPrice;
    private long volume;

    // Timestamp of the candlestick start (epoch milliseconds)
    private long timestamp;

    // Interval in seconds (e.g., 60 for 1-minute, 3600 for 1-hour)
    private int interval;

    /**
     * Update candlestick with a new trade
     */
    public void update(long price, long quantity) {
        // First trade in this candlestick
        if (volume == 0) {
            openPrice = price;
            closePrice = price;
            highPrice = price;
            lowPrice = price;
        } else {
            closePrice = price;
            highPrice = Math.max(highPrice, price);
            lowPrice = Math.min(lowPrice, price);
        }
        volume += quantity;
    }
}
