package com.stockexchange.model;

import lombok.Data;

import java.util.LinkedList;

/**
 * Manages a series of candlesticks for a specific interval.
 * Uses a ring buffer approach to limit memory usage.
 */
@Data
public class CandlestickChart {

    private final String symbol;
    private final int interval;
    private final int maxSize;
    private final LinkedList<Candlestick> candlesticks;

    public CandlestickChart(String symbol, int interval, int maxSize) {
        this.symbol = symbol;
        this.interval = interval;
        this.maxSize = maxSize;
        this.candlesticks = new LinkedList<>();
    }

    /**
     * Add a new candlestick
     */
    public void addCandlestick(Candlestick candlestick) {
        candlesticks.addLast(candlestick);

        // Remove oldest candlestick if exceeded max size
        if (candlesticks.size() > maxSize) {
            candlesticks.removeFirst();
        }
    }

    /**
     * Get the latest candlestick
     */
    public Candlestick getLatest() {
        return candlesticks.isEmpty() ? null : candlesticks.getLast();
    }

    /**
     * Get or create current candlestick for the given timestamp
     */
    public Candlestick getCurrentCandlestick(long timestamp) {
        long candlestickStart = (timestamp / (interval * 1000L)) * (interval * 1000L);

        Candlestick latest = getLatest();
        if (latest == null || latest.getTimestamp() != candlestickStart) {
            // Create new candlestick
            Candlestick newCandlestick = Candlestick.builder()
                    .timestamp(candlestickStart)
                    .interval(interval)
                    .build();
            addCandlestick(newCandlestick);
            return newCandlestick;
        }

        return latest;
    }
}
