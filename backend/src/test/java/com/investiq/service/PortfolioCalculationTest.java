package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.entity.StockHolding;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PortfolioCalculationTest {
    private StockHolding holding(String sym, String qty, String avg) {
        StockHolding h = new StockHolding();
        h.setSymbol(sym); h.setQuantity(new BigDecimal(qty)); h.setAvgBuyPrice(new BigDecimal(avg)); h.setPurchaseDate(LocalDate.now().minusDays(10));
        return h;
    }
    private QuoteView quote(String price) {
        return new QuoteView("X", "X Ltd", "NSE", "INR", new BigDecimal(price), new BigDecimal("100"), new BigDecimal("1.50"), 1L,
                null, null, LocalDateTime.now(), "DELAYED", "Test");
    }

    @Test void holdingValuesFollowFormulas() {
        HoldingView v = PortfolioService.view(holding("ABC", "10", "100"), quote("120"));
        assertEquals(new BigDecimal("1000.00"), v.invested());            // 10 x 100
        assertEquals(new BigDecimal("1200.00"), v.currentValue());        // 10 x 120
        assertEquals(new BigDecimal("200.00"), v.profitLoss());           // 1200 - 1000
        assertEquals(new BigDecimal("20.00"), v.returnPct());             // 200 / 1000 x 100
    }

    @Test void lossIsNegative() {
        HoldingView v = PortfolioService.view(holding("ABC", "4", "50"), quote("40"));
        assertEquals(new BigDecimal("-40.00"), v.profitLoss());
        assertEquals(new BigDecimal("-20.00"), v.returnPct());
    }

    @Test void missingPriceIsNotFabricated() {
        HoldingView v = PortfolioService.view(holding("ABC", "10", "100"), null);
        assertNull(v.currentPrice()); assertNull(v.currentValue()); assertNull(v.returnPct());
        assertEquals("UNAVAILABLE", v.priceStatus());
        assertEquals(new BigDecimal("1000.00"), v.invested());
    }

    @Test void summaryTotalsExcludeUnpricedFromReturn() {
        HoldingView a = PortfolioService.view(holding("A", "10", "100"), quote("110"));  // +100
        HoldingView b = PortfolioService.view(holding("B", "5", "200"), null);           // unpriced, invested 1000
        PortfolioSummary s = PortfolioService.summarize(List.of(a, b));
        assertEquals(new BigDecimal("2000.00"), s.totalInvestment());
        assertEquals(new BigDecimal("1100.00"), s.currentValue());
        assertEquals(new BigDecimal("100.00"), s.profitLoss());
        assertEquals(new BigDecimal("10.00"), s.returnPct());   // 100 / 1000 (priced only)
        assertEquals(1, s.unpricedCount());
        assertTrue(s.priceNote().contains("delayed"));
    }

    @Test void emptyPortfolioHasNoReturn() {
        PortfolioSummary s = PortfolioService.summarize(List.of());
        assertNull(s.currentValue()); assertNull(s.returnPct()); assertEquals(0, s.stockCount());
    }
}
