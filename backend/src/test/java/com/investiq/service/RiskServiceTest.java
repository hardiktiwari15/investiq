package com.investiq.service;

import com.investiq.TestData;
import com.investiq.dto.Dto.*;
import com.investiq.service.RiskService.Position;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class RiskServiceTest {
    private final Map<String, List<Candle>> hist = new HashMap<>();

    private RiskReport run(List<Position> ps, List<Candle> bench) {
        return RiskService.compute(ps, hist, bench, List.of());
    }

    @Test void emptyPortfolioHasNoScore() {
        RiskReport r = RiskService.compute(List.of(), Map.of(), null, List.of());
        assertNull(r.score());
    }

    @Test void singleStockIsMaximallyConcentrated() {
        RiskReport r = RiskService.compute(List.of(new Position("A", "IT", 1000)), Map.of(), null, List.of());
        RiskComponent c = r.components().get(0);
        assertEquals(100.0, c.score(), 1e-9);
        assertEquals(0.0, r.diversificationScore(), 1e-9);
    }

    @Test void tenEqualStocksInManySectorsHaveZeroConcentration() {
        List<Position> ps = new ArrayList<>();
        for (int i = 0; i < 10; i++) ps.add(new Position("S" + i, "Sector" + (i % 6), 100));
        RiskReport r = RiskService.compute(ps, Map.of(), null, List.of());
        assertEquals(0.0, r.components().get(0).score(), 1e-9);
        assertEquals(100.0, r.diversificationScore(), 1e-9);
    }

    @Test void scoreAndCategoryFollowThresholds() {
        RiskReport concentrated = RiskService.compute(List.of(new Position("A", "IT", 1000)), Map.of(), null, List.of());
        assertEquals(100, concentrated.score());
        assertEquals("High Risk", concentrated.category());
        List<Position> ps = new ArrayList<>();
        for (int i = 0; i < 12; i++) ps.add(new Position("S" + i, "Sector" + (i % 7), 100));
        RiskReport diversified = RiskService.compute(ps, Map.of(), null, List.of());
        assertEquals(0, diversified.score());
        assertEquals("Low Risk", diversified.category());
    }

    @Test void volatileHistoryRaisesScoreAndAddsComponents() {
        hist.put("CALM", TestData.candles(100, 300, 0.0003, 0.002, 1));
        hist.put("WILD", TestData.candles(100, 300, 0.0, 0.04, 2));
        RiskReport calm = run(List.of(new Position("CALM", "IT", 100)), null);
        RiskReport wild = run(List.of(new Position("WILD", "IT", 100)), null);
        assertEquals(4, calm.components().size());
        assertTrue(wild.portfolioVolatilityPct() > calm.portfolioVolatilityPct());
        assertTrue(wild.score() > calm.score());
    }

    @Test void riskContributionsSumToRoughly100() {
        hist.put("A", TestData.candles(100, 300, 0.0005, 0.01, 3));
        hist.put("B", TestData.candles(200, 300, 0.0002, 0.02, 4));
        RiskReport r = run(List.of(new Position("A", "IT", 500), new Position("B", "Banks", 500)), null);
        double sum = r.stocks().stream().mapToDouble(s -> s.riskContributionPct()).sum();
        assertEquals(100.0, sum, 0.5);
    }

    @Test void betaComputedAgainstBenchmark() {
        List<Candle> bench = TestData.candles(18000, 300, 0.0004, 0.008, 7);
        hist.put("A", TestData.candles(100, 300, 0.0005, 0.01, 3));
        RiskReport r = run(List.of(new Position("A", "IT", 100)), bench);
        assertNotNull(r.portfolioBeta());
    }

    @Test void missingHistoryFallsBackToConcentrationOnlyWithNote() {
        RiskReport r = RiskService.compute(List.of(new Position("A", "IT", 100), new Position("B", "Banks", 100)), Map.of(), null, List.of());
        assertEquals(2, r.components().size());
        assertTrue(r.dataNotes().stream().anyMatch(n -> n.contains("concentration only")));
        assertNull(r.portfolioVolatilityPct());
    }
}
