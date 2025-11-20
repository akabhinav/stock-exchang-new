package com.stockexchange.event;

/**
 * Interface for event handlers that subscribe to the event store
 */
public interface EventHandler {

    /**
     * Handle an event
     */
    void onEvent(Event event);
}
