package com.stockexchange.api;

import com.stockexchange.model.*;
import lombok.Data;

/**
 * Request DTO for placing an order
 */
@Data
public class OrderRequest {
    private String symbol;
    private String side;          // "BUY" or "SELL"
    private Long price;
    private String orderType;     // "LIMIT" or "MARKET"
    private Long quantity;
    private Long userId;
    private Long accountId;
    private String broker;

    /**
     * Convert request to Order domain object
     */
    public Order toOrder() {
        return Order.builder()
                .symbol(symbol)
                .side(Side.valueOf(side.toUpperCase()))
                .price(price != null ? price : 0)
                .orderType(OrderType.valueOf(orderType.toUpperCase()))
                .quantity(quantity)
                .userId(userId != null ? userId : 1L)  // Default user ID
                .accountId(accountId != null ? accountId : 1L)
                .broker(broker != null ? broker : "DEFAULT")
                .timeInForce(TimeInForce.GTC)
                .build();
    }
}
