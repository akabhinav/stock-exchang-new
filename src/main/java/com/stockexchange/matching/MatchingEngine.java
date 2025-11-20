package com.stockexchange.matching;

import com.stockexchange.event.*;
import com.stockexchange.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Matching Engine - the heart of the exchange.
 * Matches buy and sell orders using FIFO algorithm.
 */
@Slf4j
@Component
public class MatchingEngine implements EventHandler {

    // Order books per symbol
    private final Map<String, OrderBook> orderBooks;

    private final EventStore eventStore;
    private final Sequencer sequencer;

    @Autowired
    public MatchingEngine(EventStore eventStore, Sequencer sequencer) {
        this.orderBooks = new ConcurrentHashMap<>();
        this.eventStore = eventStore;
        this.sequencer = sequencer;

        // Register as event handler
        eventStore.registerHandler(this);
    }

    @Override
    public void onEvent(Event event) {
        // Process only order events
        if (event.getPayload() instanceof OrderEvent orderEvent) {
            handleOrderEvent(orderEvent);
        }
    }

    /**
     * Handle order event
     */
    private void handleOrderEvent(OrderEvent orderEvent) {
        switch (orderEvent.getEventType()) {
            case NEW_ORDER:
                handleNewOrder(orderEvent.getOrder());
                break;
            case CANCEL_ORDER:
                handleCancelOrder(orderEvent.getOrder());
                break;
            default:
                // Ignore other event types
                break;
        }
    }

    /**
     * Handle new order
     */
    public void handleNewOrder(Order order) {
        String symbol = order.getSymbol();
        OrderBook orderBook = getOrCreateOrderBook(symbol);

        log.debug("Processing new order: {} {} {} @ {} qty {}",
                order.getOrderId(), symbol, order.getSide(), order.getPrice(), order.getQuantity());

        // Try to match the order
        MatchResult matchResult = match(orderBook, order);

        // Publish execution events
        for (Execution execution : matchResult.getExecutions()) {
            publishExecution(execution);
        }

        // If order has remaining quantity, add to order book
        if (matchResult.getRemainingQuantity() > 0) {
            orderBook.addOrder(order);
            log.debug("Added order {} to book with remaining qty {}",
                    order.getOrderId(), matchResult.getRemainingQuantity());
        }
    }

    /**
     * Handle cancel order
     */
    public void handleCancelOrder(Order order) {
        String symbol = order.getSymbol();
        OrderBook orderBook = orderBooks.get(symbol);

        if (orderBook == null) {
            log.warn("Cannot cancel order {}: order book not found for {}", order.getOrderId(), symbol);
            return;
        }

        boolean cancelled = orderBook.cancelOrder(order.getOrderId());
        if (cancelled) {
            order.setStatus(OrderStatus.CANCELLED);
            log.info("Cancelled order {}", order.getOrderId());
        }
    }

    /**
     * Match order against the order book using FIFO algorithm
     */
    private MatchResult match(OrderBook orderBook, Order incomingOrder) {
        MatchResult result = MatchResult.builder()
                .matchedQuantity(0L)
                .remainingQuantity(incomingOrder.getQuantity())
                .build();

        // Get the opposite book (buy order matches with sell book and vice versa)
        Book oppositeBook = incomingOrder.getSide() == Side.BUY
                ? orderBook.getSellBook()
                : orderBook.getBuyBook();

        long leavesQuantity = incomingOrder.getLeavesQuantity();

        // Keep matching while there's quantity left and matching price levels exist
        while (leavesQuantity > 0 && canMatch(incomingOrder, oppositeBook)) {
            PriceLevel bestLevel = oppositeBook.getBestPriceLevel();
            OrderNode matchingNode = bestLevel.getFirstOrder();

            if (matchingNode == null) {
                break;
            }

            Order matchingOrder = matchingNode.getOrder();
            long matchingQuantity = Math.min(leavesQuantity, matchingOrder.getLeavesQuantity());

            // Create executions for both sides
            Execution buyExecution, sellExecution;

            if (incomingOrder.getSide() == Side.BUY) {
                buyExecution = createExecution(incomingOrder, matchingQuantity, matchingOrder.getPrice());
                sellExecution = createExecution(matchingOrder, matchingQuantity, matchingOrder.getPrice());
            } else {
                buyExecution = createExecution(matchingOrder, matchingQuantity, matchingOrder.getPrice());
                sellExecution = createExecution(incomingOrder, matchingQuantity, matchingOrder.getPrice());
            }

            // Update orders
            incomingOrder.addFill(matchingQuantity);
            matchingOrder.addFill(matchingQuantity);

            // Update result
            result.addExecution(buyExecution);
            result.addExecution(sellExecution);
            result.setMatchedQuantity(result.getMatchedQuantity() + matchingQuantity);
            result.setRemainingQuantity(incomingOrder.getLeavesQuantity());

            leavesQuantity = incomingOrder.getLeavesQuantity();

            // Remove filled order from book
            if (matchingOrder.isFilled()) {
                oppositeBook.removeOrder(matchingOrder.getPrice(), matchingNode);
                log.debug("Removed filled order {} from book", matchingOrder.getOrderId());
            } else {
                // Update volume in price level
                bestLevel.updateVolume(
                        matchingOrder.getLeavesQuantity() + matchingQuantity,
                        matchingOrder.getLeavesQuantity()
                );
            }

            log.debug("Matched {} shares of order {} with order {} at price {}",
                    matchingQuantity, incomingOrder.getOrderId(), matchingOrder.getOrderId(),
                    matchingOrder.getPrice());
        }

        result.setMatched(result.getMatchedQuantity() > 0);
        return result;
    }

    /**
     * Check if order can match with opposite book
     */
    private boolean canMatch(Order order, Book oppositeBook) {
        Long bestPrice = oppositeBook.getBestPrice();
        if (bestPrice == null) {
            return false;
        }

        // For buy orders, can match if buy price >= best ask price
        // For sell orders, can match if sell price <= best bid price
        if (order.getSide() == Side.BUY) {
            return order.getPrice() >= bestPrice;
        } else {
            return order.getPrice() <= bestPrice;
        }
    }

    /**
     * Create execution from order
     */
    private Execution createExecution(Order order, long quantity, long price) {
        return Execution.builder()
                .executionId(UUID.randomUUID())
                .orderId(order.getOrderId())
                .productId(order.getProductId())
                .symbol(order.getSymbol())
                .side(order.getSide())
                .orderType(order.getOrderType())
                .price(price)
                .quantity(quantity)
                .userId(order.getUserId())
                .accountId(order.getAccountId())
                .broker(order.getBroker())
                .executionTime(System.currentTimeMillis())
                .build();
    }

    /**
     * Publish execution event
     */
    private void publishExecution(Execution execution) {
        Event event = Event.create(EventType.ORDER_FILLED, execution, "MatchingEngine");
        sequencer.stampEvent(event);
        eventStore.publish(event);
    }

    /**
     * Get or create order book for symbol
     */
    private OrderBook getOrCreateOrderBook(String symbol) {
        return orderBooks.computeIfAbsent(symbol, OrderBook::new);
    }

    /**
     * Get order book for symbol
     */
    public OrderBook getOrderBook(String symbol) {
        return orderBooks.get(symbol);
    }

    /**
     * Get all order books
     */
    public Map<String, OrderBook> getAllOrderBooks() {
        return orderBooks;
    }
}
