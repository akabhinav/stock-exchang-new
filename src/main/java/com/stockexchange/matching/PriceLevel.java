package com.stockexchange.matching;

import com.stockexchange.model.Order;
import lombok.Data;

import java.util.UUID;

/**
 * Represents all orders at a specific price level.
 * Uses a doubly-linked list for O(1) add/remove operations.
 */
@Data
public class PriceLevel {

    private final long price;
    private long totalVolume;
    private int orderCount;

    // Head and tail of the doubly-linked list
    private OrderNode head;
    private OrderNode tail;

    public PriceLevel(long price) {
        this.price = price;
        this.totalVolume = 0;
        this.orderCount = 0;
    }

    /**
     * Add order to the tail (FIFO - new orders go to the back)
     * Time complexity: O(1)
     */
    public OrderNode addOrder(Order order) {
        OrderNode node = new OrderNode(order);

        if (head == null) {
            // First order at this price level
            head = tail = node;
        } else {
            // Add to tail
            tail.setNext(node);
            node.setPrev(tail);
            tail = node;
        }

        totalVolume += order.getLeavesQuantity();
        orderCount++;

        return node;
    }

    /**
     * Remove order from the list
     * Time complexity: O(1)
     */
    public void removeOrder(OrderNode node) {
        if (node == null) {
            return;
        }

        Order order = node.getOrder();

        // Update links
        if (node.getPrev() != null) {
            node.getPrev().setNext(node.getNext());
        } else {
            // This was the head
            head = node.getNext();
        }

        if (node.getNext() != null) {
            node.getNext().setPrev(node.getPrev());
        } else {
            // This was the tail
            tail = node.getPrev();
        }

        totalVolume -= order.getLeavesQuantity();
        orderCount--;
    }

    /**
     * Get the first order (for matching)
     * Time complexity: O(1)
     */
    public OrderNode getFirstOrder() {
        return head;
    }

    /**
     * Check if this price level is empty
     */
    public boolean isEmpty() {
        return head == null;
    }

    /**
     * Update volume when order is partially filled
     */
    public void updateVolume(long oldLeavesQty, long newLeavesQty) {
        totalVolume = totalVolume - oldLeavesQty + newLeavesQty;
    }
}
