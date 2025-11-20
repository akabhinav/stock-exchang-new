package com.stockexchange.reporter;

import com.stockexchange.event.Event;
import com.stockexchange.event.EventHandler;
import com.stockexchange.event.EventStore;
import com.stockexchange.model.Execution;
import com.stockexchange.model.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Reporter collects and stores execution reports for compliance and reconciliation.
 * Not on the critical trading path.
 */
@Slf4j
@Component
public class Reporter implements EventHandler {

    // Execution reports indexed by order ID
    private final Map<UUID, ExecutionReport> executionReports;

    // All executions for historical queries
    private final List<Execution> allExecutions;

    @Autowired
    public Reporter(EventStore eventStore) {
        this.executionReports = new ConcurrentHashMap<>();
        this.allExecutions = new ArrayList<>();

        // Register as event handler
        eventStore.registerHandler(this);
    }

    @Override
    public void onEvent(Event event) {
        // Collect execution data
        if (event.getPayload() instanceof Execution execution) {
            recordExecution(execution);
        }
    }

    /**
     * Record execution
     */
    private void recordExecution(Execution execution) {
        // Store in all executions list
        synchronized (allExecutions) {
            allExecutions.add(execution);
        }

        // Update execution report
        UUID orderId = execution.getOrderId();
        executionReports.compute(orderId, (key, report) -> {
            if (report == null) {
                report = new ExecutionReport(orderId);
            }
            report.addExecution(execution);
            return report;
        });

        log.debug("Recorded execution {} for order {}", execution.getExecutionId(), orderId);
    }

    /**
     * Get execution report for an order
     */
    public ExecutionReport getExecutionReport(UUID orderId) {
        return executionReports.get(orderId);
    }

    /**
     * Get all executions for a symbol
     */
    public List<Execution> getExecutionsBySymbol(String symbol) {
        synchronized (allExecutions) {
            return allExecutions.stream()
                    .filter(e -> e.getSymbol().equals(symbol))
                    .toList();
        }
    }

    /**
     * Get all executions for a user
     */
    public List<Execution> getExecutionsByUser(long userId) {
        synchronized (allExecutions) {
            return allExecutions.stream()
                    .filter(e -> e.getUserId() == userId)
                    .toList();
        }
    }

    /**
     * Get executions in time range
     */
    public List<Execution> getExecutionsInRange(long startTime, long endTime) {
        synchronized (allExecutions) {
            return allExecutions.stream()
                    .filter(e -> e.getExecutionTime() >= startTime && e.getExecutionTime() <= endTime)
                    .toList();
        }
    }

    /**
     * Execution report for an order
     */
    public static class ExecutionReport {
        private final UUID orderId;
        private final List<Execution> executions;
        private long totalFilledQuantity;
        private long weightedAveragePrice;

        public ExecutionReport(UUID orderId) {
            this.orderId = orderId;
            this.executions = new ArrayList<>();
            this.totalFilledQuantity = 0;
            this.weightedAveragePrice = 0;
        }

        public void addExecution(Execution execution) {
            executions.add(execution);

            // Update totals
            long totalValue = weightedAveragePrice * totalFilledQuantity;
            totalValue += execution.getPrice() * execution.getQuantity();
            totalFilledQuantity += execution.getQuantity();

            if (totalFilledQuantity > 0) {
                weightedAveragePrice = totalValue / totalFilledQuantity;
            }
        }

        public UUID getOrderId() {
            return orderId;
        }

        public List<Execution> getExecutions() {
            return new ArrayList<>(executions);
        }

        public long getTotalFilledQuantity() {
            return totalFilledQuantity;
        }

        public long getWeightedAveragePrice() {
            return weightedAveragePrice;
        }

        public int getExecutionCount() {
            return executions.size();
        }
    }
}
