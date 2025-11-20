package com.stockexchange.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Base event class for event sourcing.
 * All events in the system extend this class.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Event {

    // Event identification
    private EventType eventType;
    private long sequenceId;

    // Timestamp (epoch milliseconds)
    private long timestamp;

    // Payload (could be Order, Execution, etc.)
    private Object payload;

    // Source component
    private String source;

    /**
     * Create a new event with current timestamp
     */
    public static Event create(EventType eventType, Object payload, String source) {
        return Event.builder()
                .eventType(eventType)
                .payload(payload)
                .source(source)
                .timestamp(System.currentTimeMillis())
                .build();
    }
}
