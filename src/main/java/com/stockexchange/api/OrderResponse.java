package com.stockexchange.api;

import com.stockexchange.model.Order;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for order operations
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private String orderId;
    private String symbol;
    private String side;
    private Long price;
    private String orderType;
    private Long quantity;
    private Long filledQuantity;
    private Long remainingQuantity;
    private String status;
    private Long creationTime;
    private Long transactionTime;
    private String message;

    public static OrderResponse from(Order order) {
        return OrderResponse.builder()
                .orderId(order.getOrderId().toString())
                .symbol(order.getSymbol())
                .side(order.getSide().name())
                .price(order.getPrice())
                .orderType(order.getOrderType().name())
                .quantity(order.getQuantity())
                .filledQuantity(order.getFilledQuantity())
                .remainingQuantity(order.getRemainingQuantity())
                .status(order.getStatus().name())
                .creationTime(order.getEntryTime())
                .transactionTime(order.getTransactionTime())
                .build();
    }

    public static OrderResponse rejected(String message) {
        return OrderResponse.builder()
                .status("REJECTED")
                .message(message)
                .build();
    }
}
