package com.stockexchange.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Sequencer stamps events with monotonically increasing sequence IDs.
 * Guarantees deterministic ordering of events for replay.
 */
@Slf4j
@Component
public class Sequencer {

    private final AtomicLong sequence;

    public Sequencer() {
        this.sequence = new AtomicLong(0);
    }

    /**
     * Stamp event with next sequence ID
     */
    public long stampEvent(Event event) {
        long sequenceId = sequence.incrementAndGet();
        event.setSequenceId(sequenceId);
        return sequenceId;
    }

    /**
     * Get current sequence number
     */
    public long getCurrentSequence() {
        return sequence.get();
    }

    /**
     * Reset sequence (for testing or recovery)
     */
    public void reset() {
        sequence.set(0);
        log.info("Sequencer reset to 0");
    }

    /**
     * Set sequence to specific value (for recovery)
     */
    public void setSequence(long value) {
        sequence.set(value);
        log.info("Sequencer set to {}", value);
    }
}
