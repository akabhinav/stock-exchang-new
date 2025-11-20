package com.stockexchange.matching;

import com.stockexchange.model.Order;
import com.stockexchange.model.Side;
import lombok.Data;

import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Represents one side of the order book (buy or sell).
 * Uses TreeMap for sorted price levels with O(log n) access.
 */
@Data
public class Book {

    private final Side side;

    // Price levels sorted appropriately (ascending for sell, descending for buy)
    // Using ConcurrentSkipListMap for thread-safe sorted map
    private final NavigableMap<Long, PriceLevel> limitMap;

    public Book(Side side) {
        this.side = side;

        // Buy book: higher prices first (descending order)
        // Sell book: lower prices first (ascending order)
        if (side == Side.BUY) {
            this.limitMap = new ConcurrentSkipListMap<>(Comparator.reverseOrder());
        } else {
            this.limitMap = new ConcurrentSkipListMap<>();
        }
    }

    /**
     * Add order to the book
     * Time complexity: O(log n) for price level lookup + O(1) for adding to list = O(log n)
     */
    public OrderNode addOrder(Order order) {
        PriceLevel priceLevel = limitMap.computeIfAbsent(
                order.getPrice(),
                price -> new PriceLevel(price)
        );

        return priceLevel.addOrder(order);
    }

    /**
     * Remove order from the book
     * Time complexity: O(log n) for price level lookup + O(1) for removal = O(log n)
     */
    public void removeOrder(long price, OrderNode node) {
        PriceLevel priceLevel = limitMap.get(price);
        if (priceLevel != null) {
            priceLevel.removeOrder(node);

            // Remove price level if empty
            if (priceLevel.isEmpty()) {
                limitMap.remove(price);
            }
        }
    }

    /**
     * Get the best price level (highest for buy, lowest for sell)
     * Time complexity: O(1)
     */
    public PriceLevel getBestPriceLevel() {
        Map.Entry<Long, PriceLevel> entry = limitMap.firstEntry();
        return entry != null ? entry.getValue() : null;
    }

    /**
     * Get the best price (highest for buy, lowest for sell)
     */
    public Long getBestPrice() {
        return limitMap.isEmpty() ? null : limitMap.firstKey();
    }

    /**
     * Get price level at specific price
     */
    public PriceLevel getPriceLevel(long price) {
        return limitMap.get(price);
    }

    /**
     * Get all price levels (for market data)
     */
    public Collection<PriceLevel> getAllPriceLevels() {
        return limitMap.values();
    }

    /**
     * Get top N price levels (for L2 market data)
     */
    public List<PriceLevel> getTopPriceLevels(int depth) {
        return limitMap.values().stream()
                .limit(depth)
                .toList();
    }

    /**
     * Check if book is empty
     */
    public boolean isEmpty() {
        return limitMap.isEmpty();
    }

    /**
     * Clear the book
     */
    public void clear() {
        limitMap.clear();
    }
}
