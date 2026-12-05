package com.yubi.bondpricing.marketdata;

/**
 * Exception thrown when market-data snapshots are missing, stale, or fail curve coverage checks.
 */
public class MarketDataException extends RuntimeException {

    public MarketDataException(String message) {
        super(message);
    }
}
