package com.stockexchange.event;

import com.stockexchange.model.Order;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Event containing order information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderEvent {

    private EventType eventType;
    private Order order;
    private String reason;  // For rejections or cancellations
    private long timestamp;

    public static OrderEvent newOrder(Order order) {
        return OrderEvent.builder()
                .eventType(EventType.NEW_ORDER)
                .order(order)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    public static OrderEvent cancelOrder(Order order) {
        return OrderEvent.builder()
                .eventType(EventType.CANCEL_ORDER)
                .order(order)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    public static OrderEvent accepted(Order order) {
        return OrderEvent.builder()
                .eventType(EventType.ORDER_ACCEPTED)
                .order(order)
                .timestamp(System.currentTimeMillis())
                .build();
    }

    public static OrderEvent rejected(Order order, String reason) {
        return OrderEvent.builder()
                .eventType(EventType.ORDER_REJECTED)
                .order(order)
                .reason(reason)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
