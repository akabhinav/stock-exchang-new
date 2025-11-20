package com.stockexchange.api;

import com.stockexchange.marketdata.MarketDataPublisher;
import com.stockexchange.model.Candlestick;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for market data
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/marketdata")
public class MarketDataController {

    private final MarketDataPublisher marketDataPublisher;

    @Autowired
    public MarketDataController(MarketDataPublisher marketDataPublisher) {
        this.marketDataPublisher = marketDataPublisher;
    }

    /**
     * Get L1 market data (best bid/ask)
     * GET /api/v1/marketdata/l1/{symbol}
     */
    @GetMapping("/l1/{symbol}")
    public ResponseEntity<MarketDataPublisher.L1Data> getL1Data(@PathVariable String symbol) {
        MarketDataPublisher.L1Data data = marketDataPublisher.getL1Data(symbol.toUpperCase());

        if (data != null) {
            return ResponseEntity.ok(data);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get L2 market data (order book depth)
     * GET /api/v1/marketdata/orderbook/{symbol}?depth=10
     */
    @GetMapping("/orderbook/{symbol}")
    public ResponseEntity<MarketDataPublisher.L2Data> getOrderBook(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "10") int depth) {

        MarketDataPublisher.L2Data data = marketDataPublisher.getL2Data(symbol.toUpperCase(), depth);

        if (data != null) {
            return ResponseEntity.ok(data);
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Get candlestick chart data
     * GET /api/v1/marketdata/candles/{symbol}?interval=60&startTime=...&endTime=...
     */
    @GetMapping("/candles/{symbol}")
    public ResponseEntity<List<Candlestick>> getCandlesticks(
            @PathVariable String symbol,
            @RequestParam(defaultValue = "60") int interval,
            @RequestParam(required = false) Long startTime,
            @RequestParam(required = false) Long endTime) {

        long start = startTime != null ? startTime : System.currentTimeMillis() - 86400000L; // Default: last 24h
        long end = endTime != null ? endTime : System.currentTimeMillis();

        List<Candlestick> candlesticks = marketDataPublisher.getCandlesticks(
                symbol.toUpperCase(),
                interval,
                start,
                end
        );

        return ResponseEntity.ok(candlesticks);
    }
}
