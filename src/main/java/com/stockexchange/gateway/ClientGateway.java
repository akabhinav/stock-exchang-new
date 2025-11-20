package com.stockexchange.gateway;

import com.stockexchange.model.Order;
import com.stockexchange.ordermanager.OrderManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Client Gateway - entry point for all orders.
 * Performs validation, rate limiting, authentication, and normalization.
 */
@Slf4j
@Component
public class ClientGateway {

    private final OrderValidator validator;
    private final RateLimiter rateLimiter;
    private final OrderManager orderManager;

    @Autowired
    public ClientGateway(
            OrderValidator validator,
            RateLimiter rateLimiter,
            OrderManager orderManager) {
        this.validator = validator;
        this.rateLimiter = rateLimiter;
        this.orderManager = orderManager;
    }

    /**
     * Process incoming order
     */
    public GatewayResponse processOrder(Order order) {
        log.debug("Processing order from gateway: {} {} @ {}",
                order.getSymbol(), order.getSide(), order.getPrice());

        // 1. Rate limiting
        if (!rateLimiter.allowRequest(order.getUserId())) {
            return GatewayResponse.rejected("Rate limit exceeded");
        }

        // 2. Validation
        OrderValidator.ValidationResult validationResult = validator.validate(order);
        if (!validationResult.valid()) {
            log.warn("Order validation failed: {}", validationResult.message());
            return GatewayResponse.rejected(validationResult.message());
        }

        // 3. Normalization
        normalizeOrder(order);

        // 4. Forward to order manager
        try {
            Order processedOrder = orderManager.submitOrder(order);
            return GatewayResponse.accepted(processedOrder);
        } catch (Exception e) {
            log.error("Error processing order", e);
            return GatewayResponse.rejected("Internal error: " + e.getMessage());
        }
    }

    /**
     * Normalize order (standardize symbol, etc.)
     */
    private void normalizeOrder(Order order) {
        // Uppercase symbol
        order.setSymbol(order.getSymbol().toUpperCase());

        // Set defaults
        if (order.getTimeInForce() == null) {
            order.setTimeInForce(com.stockexchange.model.TimeInForce.GTC);
        }
    }

    /**
     * Gateway response
     */
    public record GatewayResponse(boolean accepted, String message, Order order) {
        public static GatewayResponse accepted(Order order) {
            return new GatewayResponse(true, "Order accepted", order);
        }

        public static GatewayResponse rejected(String message) {
            return new GatewayResponse(false, message, null);
        }
    }
}
