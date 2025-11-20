package com.stockexchange.matching;

import com.stockexchange.model.Execution;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of matching an order against the order book
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchResult {

    private boolean matched;
    private long matchedQuantity;
    private long remainingQuantity;

    // Executions generated from matching
    @Builder.Default
    private List<Execution> executions = new ArrayList<>();

    public void addExecution(Execution execution) {
        if (executions == null) {
            executions = new ArrayList<>();
        }
        executions.add(execution);
    }
}
