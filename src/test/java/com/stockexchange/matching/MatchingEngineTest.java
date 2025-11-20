package com.stockexchange.matching;

import com.stockexchange.event.*;
import com.stockexchange.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MatchingEngine
 */
class MatchingEngineTest {

    private MatchingEngine matchingEngine;
    private EventStore eventStore;
    private Sequencer sequencer;

    @BeforeEach
    void setUp() {
        eventStore = new EventStore();
        eventStore.init();
        sequencer = new Sequencer();
        matchingEngine = new MatchingEngine(eventStore, sequencer);
    }

    @Test
    void testSimpleMatch() throws InterruptedException {
        // Place a sell order
        Order sellOrder = createOrder(Side.SELL, 10000L, 100L);
        matchingEngine.handleNewOrder(sellOrder);

        // Place a matching buy order
        Order buyOrder = createOrder(Side.BUY, 10000L, 100L);
        matchingEngine.handleNewOrder(buyOrder);

        // Wait for async processing
        Thread.sleep(100);

        // Both orders should be fully filled
        assertEquals(OrderStatus.FILLED, buyOrder.getStatus());
        assertEquals(OrderStatus.FILLED, sellOrder.getStatus());
        assertEquals(100L, buyOrder.getFilledQuantity());
        assertEquals(100L, sellOrder.getFilledQuantity());
    }

    @Test
    void testPartialMatch() throws InterruptedException {
        // Place a sell order
        Order sellOrder = createOrder(Side.SELL, 10000L, 100L);
        matchingEngine.handleNewOrder(sellOrder);

        // Place a buy order for less quantity
        Order buyOrder = createOrder(Side.BUY, 10000L, 50L);
        matchingEngine.handleNewOrder(buyOrder);

        // Wait for async processing
        Thread.sleep(100);

        // Buy order fully filled, sell order partially filled
        assertEquals(OrderStatus.FILLED, buyOrder.getStatus());
        assertEquals(OrderStatus.PARTIALLY_FILLED, sellOrder.getStatus());
        assertEquals(50L, buyOrder.getFilledQuantity());
        assertEquals(50L, sellOrder.getFilledQuantity());
    }

    @Test
    void testNoMatch() {
        // Place a sell order at high price
        Order sellOrder = createOrder(Side.SELL, 10100L, 100L);
        matchingEngine.handleNewOrder(sellOrder);

        // Place a buy order at low price
        Order buyOrder = createOrder(Side.BUY, 10000L, 100L);
        matchingEngine.handleNewOrder(buyOrder);

        // No match should occur
        assertEquals(OrderStatus.NEW, buyOrder.getStatus());
        assertEquals(OrderStatus.NEW, sellOrder.getStatus());
        assertEquals(0L, buyOrder.getFilledQuantity());
        assertEquals(0L, sellOrder.getFilledQuantity());
    }

    @Test
    void testFIFOOrdering() throws InterruptedException {
        // Place two sell orders at same price
        Order sellOrder1 = createOrder(Side.SELL, 10000L, 50L);
        Order sellOrder2 = createOrder(Side.SELL, 10000L, 50L);
        matchingEngine.handleNewOrder(sellOrder1);
        matchingEngine.handleNewOrder(sellOrder2);

        // Place a buy order
        Order buyOrder = createOrder(Side.BUY, 10000L, 60L);
        matchingEngine.handleNewOrder(buyOrder);

        // Wait for async processing
        Thread.sleep(100);

        // First sell order should be fully filled, second partially filled
        assertEquals(OrderStatus.FILLED, sellOrder1.getStatus());
        assertEquals(OrderStatus.PARTIALLY_FILLED, sellOrder2.getStatus());
        assertEquals(50L, sellOrder1.getFilledQuantity());
        assertEquals(10L, sellOrder2.getFilledQuantity());
    }

    private Order createOrder(Side side, long price, long quantity) {
        return Order.builder()
                .orderId(UUID.randomUUID())
                .symbol("AAPL")
                .side(side)
                .price(price)
                .quantity(quantity)
                .filledQuantity(0L)
                .remainingQuantity(quantity)
                .orderType(OrderType.LIMIT)
                .status(OrderStatus.NEW)
                .userId(1L)
                .accountId(1L)
                .build();
    }
}
