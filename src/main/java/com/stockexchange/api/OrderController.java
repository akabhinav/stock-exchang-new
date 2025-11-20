package com.stockexchange.api;

import com.stockexchange.gateway.ClientGateway;
import com.stockexchange.model.Order;
import com.stockexchange.ordermanager.OrderManager;
import com.stockexchange.reporter.Reporter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * REST API for order operations
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final ClientGateway clientGateway;
    private final OrderManager orderManager;
    private final Reporter reporter;

    @Autowired
    public OrderController(
            ClientGateway clientGateway,
            OrderManager orderManager,
            Reporter reporter) {
        this.clientGateway = clientGateway;
        this.orderManager = orderManager;
        this.reporter = reporter;
    }

    /**
     * Place a new order
     * POST /api/v1/orders
     */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@RequestBody OrderRequest request) {
        log.info("Received order request: {}", request);

        try {
            Order order = request.toOrder();
            ClientGateway.GatewayResponse response = clientGateway.processOrder(order);

            if (response.accepted()) {
                return ResponseEntity.ok(OrderResponse.from(response.order()));
            } else {
                return ResponseEntity
                        .status(HttpStatus.BAD_REQUEST)
                        .body(OrderResponse.rejected(response.message()));
            }
        } catch (Exception e) {
            log.error("Error placing order", e);
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(OrderResponse.rejected("Internal error: " + e.getMessage()));
        }
    }

    /**
     * Cancel an order
     * DELETE /api/v1/orders/{orderId}
     */
    @DeleteMapping("/{orderId}")
    public ResponseEntity<Map<String, Object>> cancelOrder(@PathVariable String orderId) {
        log.info("Cancelling order: {}", orderId);

        try {
            UUID uuid = UUID.fromString(orderId);
            boolean cancelled = orderManager.cancelOrder(uuid);

            if (cancelled) {
                return ResponseEntity.ok(Map.of(
                        "success", true,
                        "message", "Order cancelled successfully"
                ));
            } else {
                return ResponseEntity
                        .status(HttpStatus.BAD_REQUEST)
                        .body(Map.of(
                                "success", false,
                                "message", "Order not found or cannot be cancelled"
                        ));
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "success", false,
                            "message", "Invalid order ID format"
                    ));
        } catch (Exception e) {
            log.error("Error cancelling order", e);
            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of(
                            "success", false,
                            "message", "Internal error: " + e.getMessage()
                    ));
        }
    }

    /**
     * Get order by ID
     * GET /api/v1/orders/{orderId}
     */
    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String orderId) {
        try {
            UUID uuid = UUID.fromString(orderId);
            Order order = orderManager.getOrder(uuid);

            if (order != null) {
                return ResponseEntity.ok(OrderResponse.from(order));
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get execution report for an order
     * GET /api/v1/orders/{orderId}/executions
     */
    @GetMapping("/{orderId}/executions")
    public ResponseEntity<Reporter.ExecutionReport> getExecutionReport(@PathVariable String orderId) {
        try {
            UUID uuid = UUID.fromString(orderId);
            Reporter.ExecutionReport report = reporter.getExecutionReport(uuid);

            if (report != null) {
                return ResponseEntity.ok(report);
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
