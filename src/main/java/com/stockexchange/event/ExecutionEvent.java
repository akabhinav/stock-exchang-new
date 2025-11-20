package com.stockexchange.event;

import com.stockexchange.model.Execution;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Event containing execution (fill) information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionEvent {

    private EventType eventType;
    private Execution buyExecution;   // Execution for buy side
    private Execution sellExecution;  // Execution for sell side
    private long timestamp;

    public static ExecutionEvent filled(Execution buyExecution, Execution sellExecution) {
        return ExecutionEvent.builder()
                .eventType(EventType.ORDER_FILLED)
                .buyExecution(buyExecution)
                .sellExecution(sellExecution)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
