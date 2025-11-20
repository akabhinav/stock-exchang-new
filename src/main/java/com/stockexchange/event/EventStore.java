package com.stockexchange.event;

import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.Disruptor;
import com.lmax.disruptor.util.DaemonThreadFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Event Store using LMAX Disruptor for high-performance event processing.
 * Acts as both message queue and event log.
 */
@Slf4j
@Component
public class EventStore {

    private static final int RING_BUFFER_SIZE = 1024 * 64; // Must be power of 2

    private Disruptor<Event> disruptor;
    private RingBuffer<Event> ringBuffer;

    // Event handlers (subscribers)
    private final List<EventHandler> eventHandlers;

    // Event log for replay (in production, this would be persisted to disk)
    private final List<Event> eventLog;

    public EventStore() {
        this.eventHandlers = new CopyOnWriteArrayList<>();
        this.eventLog = new ArrayList<>();
    }

    @PostConstruct
    public void init() {
        // Create the disruptor
        disruptor = new Disruptor<>(
                Event::new,
                RING_BUFFER_SIZE,
                DaemonThreadFactory.INSTANCE
        );

        // Set up event processor
        disruptor.handleEventsWith((event, sequence, endOfBatch) -> {
            // Archive event
            synchronized (eventLog) {
                eventLog.add(cloneEvent(event));
            }

            // Notify all handlers
            for (EventHandler handler : eventHandlers) {
                try {
                    handler.onEvent(event);
                } catch (Exception e) {
                    log.error("Error processing event in handler", e);
                }
            }
        });

        // Start the disruptor
        disruptor.start();
        ringBuffer = disruptor.getRingBuffer();

        log.info("EventStore initialized with ring buffer size: {}", RING_BUFFER_SIZE);
    }

    /**
     * Publish event to the event store
     */
    public void publish(Event event) {
        long sequence = ringBuffer.next();
        try {
            Event eventSlot = ringBuffer.get(sequence);
            copyEvent(event, eventSlot);
        } finally {
            ringBuffer.publish(sequence);
        }
    }

    /**
     * Register event handler
     */
    public void registerHandler(EventHandler handler) {
        eventHandlers.add(handler);
        log.info("Registered event handler: {}", handler.getClass().getSimpleName());
    }

    /**
     * Unregister event handler
     */
    public void unregisterHandler(EventHandler handler) {
        eventHandlers.remove(handler);
    }

    /**
     * Get all events (for replay)
     */
    public List<Event> getAllEvents() {
        synchronized (eventLog) {
            return new ArrayList<>(eventLog);
        }
    }

    /**
     * Get events starting from sequence
     */
    public List<Event> getEventsFrom(long sequenceId) {
        synchronized (eventLog) {
            return eventLog.stream()
                    .filter(e -> e.getSequenceId() >= sequenceId)
                    .toList();
        }
    }

    /**
     * Replay events to a handler
     */
    public void replayEvents(EventHandler handler) {
        List<Event> events = getAllEvents();
        log.info("Replaying {} events", events.size());

        for (Event event : events) {
            handler.onEvent(event);
        }
    }

    /**
     * Clear event log (use with caution)
     */
    public void clearEventLog() {
        synchronized (eventLog) {
            eventLog.clear();
        }
        log.warn("Event log cleared");
    }

    @PreDestroy
    public void shutdown() {
        if (disruptor != null) {
            disruptor.shutdown();
            log.info("EventStore shutdown");
        }
    }

    /**
     * Copy event data (for ring buffer)
     */
    private void copyEvent(Event source, Event target) {
        target.setEventType(source.getEventType());
        target.setSequenceId(source.getSequenceId());
        target.setTimestamp(source.getTimestamp());
        target.setPayload(source.getPayload());
        target.setSource(source.getSource());
    }

    /**
     * Clone event (for archiving)
     */
    private Event cloneEvent(Event source) {
        return Event.builder()
                .eventType(source.getEventType())
                .sequenceId(source.getSequenceId())
                .timestamp(source.getTimestamp())
                .payload(source.getPayload())
                .source(source.getSource())
                .build();
    }
}
