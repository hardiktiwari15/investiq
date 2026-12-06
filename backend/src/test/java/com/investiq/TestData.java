package com.investiq;

import com.investiq.dto.Dto.Candle;
import com.investiq.market.ChartData;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Synthetic price series used ONLY in tests. */
public final class TestData {
    private TestData() {}

    public static List<Candle> candles(double start, int days, double dailyDrift, double noise, long seed) {
        Random rnd = new Random(seed);
        List<Candle> out = new ArrayList<>();
        double p = start;
        LocalDate d = LocalDate.now().minusDays(days);
        for (int i = 0; i < days; i++) {
            p = p * (1 + dailyDrift + (rnd.nextDouble() - 0.5) * 2 * noise);
            do { d = d.plusDays(1); } while (d.getDayOfWeek().getValue() > 5);
            out.add(new Candle(d, p, p * 1.01, p * 0.99, p, 100_000 + rnd.nextInt(50_000)));
        }
        return out;
    }

    public static ChartData chart(String symbol, double start, int days, double drift, double noise, long seed) {
        List<Candle> c = candles(start, days, drift, noise, seed);
        double last = c.get(c.size() - 1).close();
        return new ChartData(symbol, symbol + " Ltd", "NSE", "INR", last, LocalDateTime.now(), last * 1.1, last * 0.8, c, "Test");
    }
}
