package com.stockexchange.ordermanager;

import com.stockexchange.event.*;
import com.stockexchange.model.Order;
import com.stockexchange.model.OrderStatus;
import com.stockexchange.risk.RiskManager;
import com.stockexchange.wallet.WalletService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Order Manager manages the lifecycle of orders.
 * Uses event sourcing to track order state changes.
 */
@Slf4j
@Component
public class OrderManager implements EventHandler {

    // Order states indexed by order ID
    private final Map<UUID, Order> orders;

    private final EventStore eventStore;
    private final Sequencer sequencer;
    private final RiskManager riskManager;
    private final WalletService walletService;

    @Autowired
    public OrderManager(
            EventStore eventStore,
            Sequencer sequencer,
            RiskManager riskManager,
            WalletService walletService) {

        this.orders = new ConcurrentHashMap<>();
        this.eventStore = eventStore;
        this.sequencer = sequencer;
        this.riskManager = riskManager;
        this.walletService = walletService;

        // Register as event handler
        eventStore.registerHandler(this);
    }

    @Override
    public void onEvent(Event event) {
        // Update order states based on events
        if (event.getPayload() instanceof OrderEvent orderEvent) {
            updateOrderState(orderEvent);
        }
    }

    /**
     * Submit new order
     */
    public Order submitOrder(Order order) {
        // Set initial state
        order.setOrderId(UUID.randomUUID());
        order.setStatus(OrderStatus.NEW);
        order.setEntryTime(System.currentTimeMillis());
        order.setTransactionTime(System.currentTimeMillis());
        order.setFilledQuantity(0);
        order.setRemainingQuantity(order.getQuantity());

        log.info("Submitting order: {} {} {} @ {} qty {}",
                order.getOrderId(), order.getSymbol(), order.getSide(),
                order.getPrice(), order.getQuantity());

        // Risk check
        if (!riskManager.checkRisk(order)) {
            order.setStatus(OrderStatus.REJECTED);
            log.warn("Order {} rejected by risk check", order.getOrderId());
            return order;
        }

        // Check wallet and reserve funds
        long requiredFunds = calculateRequiredFunds(order);
        if (!walletService.reserveFunds(order.getUserId(), requiredFunds)) {
            order.setStatus(OrderStatus.REJECTED);
            log.warn("Order {} rejected: insufficient funds", order.getOrderId());
            return order;
        }

        // Store order
        orders.put(order.getOrderId(), order);

        // Publish new order event
        OrderEvent orderEvent = OrderEvent.newOrder(order);
        Event event = Event.create(EventType.NEW_ORDER, orderEvent, "OrderManager");
        sequencer.stampEvent(event);
        order.setSequenceId(event.getSequenceId());
        eventStore.publish(event);

        log.info("Order {} submitted successfully", order.getOrderId());
        return order;
    }

    /**
     * Cancel order
     */
    public boolean cancelOrder(UUID orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            log.warn("Cannot cancel order {}: not found", orderId);
            return false;
        }

        if (order.getStatus() == OrderStatus.FILLED ||
            order.getStatus() == OrderStatus.CANCELLED) {
            log.warn("Cannot cancel order {}: already in terminal state {}", orderId, order.getStatus());
            return false;
        }

        // Release reserved funds
        long reservedFunds = calculateRequiredFunds(order);
        walletService.releaseFunds(order.getUserId(), reservedFunds);

        // Update order status
        order.setStatus(OrderStatus.CANCELLED);
        order.setTransactionTime(System.currentTimeMillis());

        // Publish cancel event
        OrderEvent orderEvent = OrderEvent.cancelOrder(order);
        Event event = Event.create(EventType.CANCEL_ORDER, orderEvent, "OrderManager");
        sequencer.stampEvent(event);
        eventStore.publish(event);

        log.info("Order {} cancelled", orderId);
        return true;
    }

    /**
     * Get order by ID
     */
    public Order getOrder(UUID orderId) {
        return orders.get(orderId);
    }

    /**
     * Get all orders for a user
     */
    public Map<UUID, Order> getOrdersByUser(long userId) {
        Map<UUID, Order> userOrders = new ConcurrentHashMap<>();
        orders.values().stream()
                .filter(order -> order.getUserId() == userId)
                .forEach(order -> userOrders.put(order.getOrderId(), order));
        return userOrders;
    }

    /**
     * Update order state based on events
     */
    private void updateOrderState(OrderEvent orderEvent) {
        Order order = orderEvent.getOrder();

        switch (orderEvent.getEventType()) {
            case NEW_ORDER:
                orders.put(order.getOrderId(), order);
                break;

            case ORDER_FILLED:
            case ORDER_PARTIALLY_FILLED:
                Order existingOrder = orders.get(order.getOrderId());
                if (existingOrder != null) {
                    existingOrder.setFilledQuantity(order.getFilledQuantity());
                    existingOrder.setRemainingQuantity(order.getRemainingQuantity());
                    existingOrder.setStatus(order.getStatus());
                    existingOrder.setTransactionTime(System.currentTimeMillis());

                    // Release funds for filled portion
                    if (existingOrder.getStatus() == OrderStatus.FILLED) {
                        long reservedFunds = calculateRequiredFunds(existingOrder);
                        walletService.releaseFunds(existingOrder.getUserId(), reservedFunds);
                    }
                }
                break;

            case ORDER_CANCELLED:
                Order cancelledOrder = orders.get(order.getOrderId());
                if (cancelledOrder != null) {
                    cancelledOrder.setStatus(OrderStatus.CANCELLED);
                    cancelledOrder.setTransactionTime(System.currentTimeMillis());
                }
                break;

            default:
                break;
        }
    }

    /**
     * Calculate required funds for an order
     */
    private long calculateRequiredFunds(Order order) {
        return order.getPrice() * order.getRemainingQuantity();
    }
}
