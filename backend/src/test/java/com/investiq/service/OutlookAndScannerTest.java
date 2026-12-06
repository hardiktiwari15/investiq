package com.investiq.service;

import com.investiq.TestData;
import com.investiq.dto.Dto.*;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OutlookAndScannerTest {
    private static List<Double> closes(double drift, long seed) {
        return TestData.candles(100, 120, drift, 0.003, seed).stream().map(Candle::close).toList();
    }

    @Test void uptrendFavoursBullishScenario() {
        OutlookReport r = OutlookService.compute(Map.of("A", 100.0), Map.of("A", closes(0.004, 1)), 0.6, 20.0, List.of());
        double bull = r.scenarios().get(0).weightPct(), bear = r.scenarios().get(2).weightPct();
        assertTrue(bull > bear);
        assertEquals(100.0, r.scenarios().stream().mapToDouble(Scenario::weightPct).sum(), 0.2);
        assertTrue(r.disclaimer().contains("not predictions"));
    }

    @Test void downtrendFavoursBearishScenario() {
        OutlookReport r = OutlookService.compute(Map.of("A", 100.0), Map.of("A", closes(-0.004, 2)), -0.6, 20.0, List.of());
        assertTrue(r.scenarios().get(2).weightPct() > r.scenarios().get(0).weightPct());
    }

    @Test void noHistoryGivesNoScenarios() {
        OutlookReport r = OutlookService.compute(Map.of("A", 100.0), Map.of(), null, null, List.of());
        assertTrue(r.scenarios().isEmpty());
    }

    @Test void scannerRowAndFilters() {
        var row = ScannerService.row("A.NS", TestData.chart("A.NS", 100, 300, 0.002, 0.002, 5));
        assertNotNull(row.rsi14()); assertNotNull(row.sma50());
        assertTrue(row.rsi14() >= 0 && row.rsi14() <= 100);
        assertTrue(ScannerService.matches(row, new ScannerRequest(null, 0.0, 100.0, null, null, null, null, null, null)));
        assertFalse(ScannerService.matches(row, new ScannerRequest(null, 101.0, null, null, null, null, null, null, null)));
        boolean wantsDeath = ScannerService.matches(row, new ScannerRequest(null, null, null, "DEATH", null, null, null, null, null));
        assertEquals("DEATH".equals(row.crossover()), wantsDeath);
    }
}
