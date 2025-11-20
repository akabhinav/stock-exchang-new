package com.stockexchange.matching;

import com.stockexchange.model.Order;
import lombok.Data;

/**
 * Node in a doubly-linked list for O(1) insertion and deletion.
 * Used to maintain orders at a specific price level.
 */
@Data
public class OrderNode {
    private Order order;
    private OrderNode prev;
    private OrderNode next;

    public OrderNode(Order order) {
        this.order = order;
    }
}
