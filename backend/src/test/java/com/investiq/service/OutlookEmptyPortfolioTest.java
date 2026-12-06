package com.investiq.service;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class OutlookEmptyPortfolioTest {
    @Test void benchmarkSeriesProducesThreeScenarios() {
        List<Double> up = new ArrayList<>();
        for (int i = 0; i < 120; i++) up.add(100 + i * 0.5);
        var r = OutlookService.compute(Map.of("^NSEI", 1.0), Map.of("^NSEI", up), null, 12.0, new ArrayList<>());
        assertEquals(3, r.scenarios().size());
        assertTrue(r.compositeSignal() > 0);
    }
}
