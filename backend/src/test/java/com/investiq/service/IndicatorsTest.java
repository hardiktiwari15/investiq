package com.investiq.service;

import com.investiq.util.Indicators;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class IndicatorsTest {
    @Test void smaAveragesLastN() { assertEquals(4.0, Indicators.sma(List.of(1.0, 2.0, 3.0, 4.0, 5.0), 3), 1e-9); }
    @Test void smaNullWhenShort() { assertNull(Indicators.sma(List.of(1.0), 3)); }
    @Test void rsiIs100ForOnlyGains() {
        List<Double> up = IntStream.range(0, 30).mapToObj(i -> 100.0 + i).toList();
        assertEquals(100.0, Indicators.rsi(up, 14), 1e-9);
    }
    @Test void rsiIsLowForOnlyLosses() {
        List<Double> down = IntStream.range(0, 30).mapToObj(i -> 100.0 - i).toList();
        assertEquals(0.0, Indicators.rsi(down, 14), 1e-9);
    }
    @Test void maxDrawdownFindsPeakToTrough() { assertEquals(0.5, Indicators.maxDrawdown(List.of(100.0, 200.0, 100.0, 150.0)), 1e-9); }
    @Test void volatilityOfConstantReturnsIsZero() { assertEquals(0.0, Indicators.annualVolatility(List.of(0.01, 0.01, 0.01, 0.01)), 1e-12); }
    @Test void betaOfIdenticalSeriesIsOne() {
        List<Double> r = IntStream.range(0, 60).mapToObj(i -> Math.sin(i) / 50).toList();
        assertEquals(1.0, Indicators.beta(r, r), 1e-9);
    }
    @Test void betaOfDoubledSeriesIsTwo() {
        List<Double> m = IntStream.range(0, 60).mapToObj(i -> Math.sin(i) / 50).toList();
        List<Double> a = m.stream().map(x -> x * 2).toList();
        assertEquals(2.0, Indicators.beta(a, m), 1e-9);
    }
}
