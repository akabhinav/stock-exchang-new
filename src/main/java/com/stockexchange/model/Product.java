package com.stockexchange.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Represents a tradable product (stock symbol) in the exchange
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    // Unique product identifier
    private int productId;

    // Symbol information
    private String symbol;           // Trading symbol (e.g., "AAPL")
    private String displaySymbol;    // UI display symbol
    private String description;      // Full company name

    // Trading parameters
    private int lotSize;            // Minimum trading quantity
    private BigDecimal tickSize;    // Minimum price increment

    // Currency
    private Currency quoteCurrency;   // Currency for quoting price
    private Currency settleCurrency;  // Currency for settlement

    // Trading status
    private boolean tradingEnabled;

    // Limits
    private long maxOrderQuantity;
    private long minOrderQuantity;

    /**
     * Validate if price conforms to tick size
     */
    public boolean isValidPrice(long price) {
        BigDecimal priceDecimal = BigDecimal.valueOf(price);
        BigDecimal remainder = priceDecimal.remainder(tickSize);
        return remainder.compareTo(BigDecimal.ZERO) == 0;
    }

    /**
     * Validate if quantity conforms to lot size
     */
    public boolean isValidQuantity(long quantity) {
        return quantity % lotSize == 0
            && quantity >= minOrderQuantity
            && quantity <= maxOrderQuantity;
    }
}
