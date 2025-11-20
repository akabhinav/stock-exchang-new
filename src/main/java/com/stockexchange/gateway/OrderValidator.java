package com.stockexchange.gateway;

import com.stockexchange.model.Order;
import com.stockexchange.model.OrderType;
import com.stockexchange.model.Side;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Validates orders at the gateway level
 */
@Slf4j
@Component
public class OrderValidator {

    /**
     * Validate order
     */
    public ValidationResult validate(Order order) {
        // Check required fields
        if (order.getSymbol() == null || order.getSymbol().isEmpty()) {
            return ValidationResult.invalid("Symbol is required");
        }

        if (order.getSide() == null) {
            return ValidationResult.invalid("Side is required");
        }

        if (order.getOrderType() == null) {
            return ValidationResult.invalid("Order type is required");
        }

        // Validate quantity
        if (order.getQuantity() <= 0) {
            return ValidationResult.invalid("Quantity must be positive");
        }

        if (order.getQuantity() > 1_000_000) {
            return ValidationResult.invalid("Quantity too large");
        }

        // Validate price for limit orders
        if (order.getOrderType() == OrderType.LIMIT) {
            if (order.getPrice() <= 0) {
                return ValidationResult.invalid("Price must be positive for limit orders");
            }

            if (order.getPrice() > 1_000_000L) {
                return ValidationResult.invalid("Price too high");
            }
        }

        // Validate user ID
        if (order.getUserId() <= 0) {
            return ValidationResult.invalid("Valid user ID is required");
        }

        return ValidationResult.valid();
    }

    /**
     * Validation result
     */
    public record ValidationResult(boolean valid, String message) {
        public static ValidationResult valid() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult invalid(String message) {
            return new ValidationResult(false, message);
        }
    }
}
