package com.stockexchange.matching;

import com.stockexchange.model.Order;
import com.stockexchange.model.Side;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central limit order book (CLOB) for a trading symbol.
 * Maintains buy and sell books and provides matching functionality.
 */
@Slf4j
@Data
public class OrderBook {

    private final String symbol;
    private final Book buyBook;
    private final Book sellBook;

    // Fast lookup of orders by order ID
    // Maps orderId -> (price, OrderNode) for O(1) cancellation
    private final Map<UUID, OrderLocation> orderMap;

    public OrderBook(String symbol) {
        this.symbol = symbol;
        this.buyBook = new Book(Side.BUY);
        this.sellBook = new Book(Side.SELL);
        this.orderMap = new ConcurrentHashMap<>();
    }

    /**
     * Add order to the appropriate book
     */
    public void addOrder(Order order) {
        Book book = order.getSide() == Side.BUY ? buyBook : sellBook;
        OrderNode node = book.addOrder(order);

        // Store location for fast cancellation
        orderMap.put(order.getOrderId(), new OrderLocation(order.getPrice(), node));

        log.debug("Added order {} to {} book at price {}",
                order.getOrderId(), order.getSide(), order.getPrice());
    }

    /**
     * Cancel order
     * Time complexity: O(1) for lookup + O(log n) for removal
     */
    public boolean cancelOrder(UUID orderId) {
        OrderLocation location = orderMap.get(orderId);
        if (location == null) {
            log.warn("Cannot cancel order {}: not found", orderId);
            return false;
        }

        Order order = location.getNode().getOrder();
        Book book = order.getSide() == Side.BUY ? buyBook : sellBook;

        book.removeOrder(location.getPrice(), location.getNode());
        orderMap.remove(orderId);

        log.debug("Cancelled order {} from {} book", orderId, order.getSide());
        return true;
    }

    /**
     * Get order by ID
     */
    public Order getOrder(UUID orderId) {
        OrderLocation location = orderMap.get(orderId);
        return location != null ? location.getNode().getOrder() : null;
    }

    /**
     * Get best bid price (highest buy price)
     */
    public Long getBestBid() {
        return buyBook.getBestPrice();
    }

    /**
     * Get best ask price (lowest sell price)
     */
    public Long getBestAsk() {
        return sellBook.getBestPrice();
    }

    /**
     * Get best bid price level
     */
    public PriceLevel getBestBidLevel() {
        return buyBook.getBestPriceLevel();
    }

    /**
     * Get best ask price level
     */
    public PriceLevel getBestAskLevel() {
        return sellBook.getBestPriceLevel();
    }

    /**
     * Get spread (difference between best ask and best bid)
     */
    public Long getSpread() {
        Long bestBid = getBestBid();
        Long bestAsk = getBestAsk();

        if (bestBid == null || bestAsk == null) {
            return null;
        }

        return bestAsk - bestBid;
    }

    /**
     * Get mid price (average of best bid and best ask)
     */
    public Long getMidPrice() {
        Long bestBid = getBestBid();
        Long bestAsk = getBestAsk();

        if (bestBid == null || bestAsk == null) {
            return null;
        }

        return (bestBid + bestAsk) / 2;
    }

    /**
     * Get book depth (number of price levels on each side)
     */
    public Map<String, Integer> getDepth() {
        Map<String, Integer> depth = new HashMap<>();
        depth.put("bid", buyBook.getLimitMap().size());
        depth.put("ask", sellBook.getLimitMap().size());
        return depth;
    }

    /**
     * Clear the order book
     */
    public void clear() {
        buyBook.clear();
        sellBook.clear();
        orderMap.clear();
    }

    /**
     * Helper class to store order location for fast cancellation
     */
    @Data
    public static class OrderLocation {
        private final long price;
        private final OrderNode node;
    }
}
