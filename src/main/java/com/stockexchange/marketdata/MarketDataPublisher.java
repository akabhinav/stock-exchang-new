package com.stockexchange.marketdata;

import com.stockexchange.event.Event;
import com.stockexchange.event.EventHandler;
import com.stockexchange.event.EventStore;
import com.stockexchange.matching.MatchingEngine;
import com.stockexchange.matching.OrderBook;
import com.stockexchange.matching.PriceLevel;
import com.stockexchange.model.Candlestick;
import com.stockexchange.model.CandlestickChart;
import com.stockexchange.model.Execution;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Market Data Publisher subscribes to execution events and builds market data.
 * Provides L1, L2, L3 order book data and candlestick charts.
 */
@Slf4j
@Component
public class MarketDataPublisher implements EventHandler {

    // Candlestick charts per symbol per interval
    // Key: symbol-interval, Value: CandlestickChart
    private final Map<String, CandlestickChart> candlestickCharts;

    // Max candlesticks to keep in memory
    private static final int MAX_CANDLESTICKS = 1000;

    // Supported intervals (in seconds)
    private static final int[] INTERVALS = {60, 300, 3600, 86400}; // 1min, 5min, 1hour, 1day

    private final MatchingEngine matchingEngine;

    @Autowired
    public MarketDataPublisher(EventStore eventStore, MatchingEngine matchingEngine) {
        this.candlestickCharts = new ConcurrentHashMap<>();
        this.matchingEngine = matchingEngine;

        // Register as event handler
        eventStore.registerHandler(this);
    }

    @Override
    public void onEvent(Event event) {
        // Process execution events
        if (event.getPayload() instanceof Execution execution) {
            updateCandlesticks(execution);
        }
    }

    /**
     * Update candlestick charts with new execution
     */
    private void updateCandlesticks(Execution execution) {
        String symbol = execution.getSymbol();
        long price = execution.getPrice();
        long quantity = execution.getQuantity();
        long timestamp = execution.getExecutionTime();

        // Update all interval charts
        for (int interval : INTERVALS) {
            String key = symbol + "-" + interval;
            CandlestickChart chart = candlestickCharts.computeIfAbsent(
                    key,
                    k -> new CandlestickChart(symbol, interval, MAX_CANDLESTICKS)
            );

            Candlestick candlestick = chart.getCurrentCandlestick(timestamp);
            candlestick.update(price, quantity);
        }
    }

    /**
     * Get L1 market data (best bid/ask)
     */
    public L1Data getL1Data(String symbol) {
        OrderBook orderBook = matchingEngine.getOrderBook(symbol);
        if (orderBook == null) {
            return null;
        }

        PriceLevel bestBid = orderBook.getBestBidLevel();
        PriceLevel bestAsk = orderBook.getBestAskLevel();

        return new L1Data(
                symbol,
                bestBid != null ? bestBid.getPrice() : null,
                bestBid != null ? bestBid.getTotalVolume() : 0,
                bestAsk != null ? bestAsk.getPrice() : null,
                bestAsk != null ? bestAsk.getTotalVolume() : 0,
                System.currentTimeMillis()
        );
    }

    /**
     * Get L2 market data (multiple price levels)
     */
    public L2Data getL2Data(String symbol, int depth) {
        OrderBook orderBook = matchingEngine.getOrderBook(symbol);
        if (orderBook == null) {
            return null;
        }

        List<PriceLevel> bids = orderBook.getBuyBook().getTopPriceLevels(depth);
        List<PriceLevel> asks = orderBook.getSellBook().getTopPriceLevels(depth);

        List<L2Data.PriceQuantity> bidLevels = bids.stream()
                .map(pl -> new L2Data.PriceQuantity(pl.getPrice(), pl.getTotalVolume()))
                .toList();

        List<L2Data.PriceQuantity> askLevels = asks.stream()
                .map(pl -> new L2Data.PriceQuantity(pl.getPrice(), pl.getTotalVolume()))
                .toList();

        return new L2Data(symbol, bidLevels, askLevels, System.currentTimeMillis());
    }

    /**
     * Get candlestick data
     */
    public List<Candlestick> getCandlesticks(String symbol, int interval, long startTime, long endTime) {
        String key = symbol + "-" + interval;
        CandlestickChart chart = candlestickCharts.get(key);

        if (chart == null) {
            return List.of();
        }

        return chart.getCandlesticks().stream()
                .filter(c -> c.getTimestamp() >= startTime && c.getTimestamp() <= endTime)
                .toList();
    }

    /**
     * L1 market data (best bid/ask)
     */
    public record L1Data(
            String symbol,
            Long bestBidPrice,
            long bestBidQuantity,
            Long bestAskPrice,
            long bestAskQuantity,
            long timestamp
    ) {}

    /**
     * L2 market data (multiple price levels)
     */
    public record L2Data(
            String symbol,
            List<PriceQuantity> bids,
            List<PriceQuantity> asks,
            long timestamp
    ) {
        public record PriceQuantity(long price, long quantity) {}
    }
}
