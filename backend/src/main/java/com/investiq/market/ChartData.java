package com.investiq.market;

import com.investiq.dto.Dto.Candle;
import java.time.LocalDateTime;
import java.util.List;

/** Raw provider payload: metadata plus daily candles (oldest first). */
public record ChartData(String symbol, String companyName, String exchange, String currency, double lastPrice,
                        LocalDateTime lastPriceTime, Double fiftyTwoWeekHigh, Double fiftyTwoWeekLow,
                        List<Candle> candles, String source) {}
