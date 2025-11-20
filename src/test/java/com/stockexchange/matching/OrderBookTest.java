package com.stockexchange.matching;

import com.stockexchange.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for OrderBook
 */
class OrderBookTest {

    private OrderBook orderBook;

    @BeforeEach
    void setUp() {
        orderBook = new OrderBook("AAPL");
    }

    @Test
    void testAddBuyOrder() {
        Order order = createOrder(Side.BUY, 10000L, 100L);
        orderBook.addOrder(order);

        assertEquals(10000L, orderBook.getBestBid());
        assertNull(orderBook.getBestAsk());
    }

    @Test
    void testAddSellOrder() {
        Order order = createOrder(Side.SELL, 10100L, 100L);
        orderBook.addOrder(order);

        assertNull(orderBook.getBestBid());
        assertEquals(10100L, orderBook.getBestAsk());
    }

    @Test
    void testMultipleBuyOrders() {
        orderBook.addOrder(createOrder(Side.BUY, 10000L, 100L));
        orderBook.addOrder(createOrder(Side.BUY, 10100L, 200L));
        orderBook.addOrder(createOrder(Side.BUY, 9900L, 150L));

        // Best bid should be highest price
        assertEquals(10100L, orderBook.getBestBid());
    }

    @Test
    void testMultipleSellOrders() {
        orderBook.addOrder(createOrder(Side.SELL, 10200L, 100L));
        orderBook.addOrder(createOrder(Side.SELL, 10100L, 200L));
        orderBook.addOrder(createOrder(Side.SELL, 10300L, 150L));

        // Best ask should be lowest price
        assertEquals(10100L, orderBook.getBestAsk());
    }

    @Test
    void testCancelOrder() {
        Order order = createOrder(Side.BUY, 10000L, 100L);
        orderBook.addOrder(order);

        assertTrue(orderBook.cancelOrder(order.getOrderId()));
        assertNull(orderBook.getBestBid());
    }

    @Test
    void testCancelNonExistentOrder() {
        assertFalse(orderBook.cancelOrder(UUID.randomUUID()));
    }

    @Test
    void testGetSpread() {
        orderBook.addOrder(createOrder(Side.BUY, 10000L, 100L));
        orderBook.addOrder(createOrder(Side.SELL, 10100L, 100L));

        assertEquals(100L, orderBook.getSpread());
    }

    @Test
    void testGetMidPrice() {
        orderBook.addOrder(createOrder(Side.BUY, 10000L, 100L));
        orderBook.addOrder(createOrder(Side.SELL, 10100L, 100L));

        assertEquals(10050L, orderBook.getMidPrice());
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
