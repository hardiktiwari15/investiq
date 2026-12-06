package com.investiq.service;

import com.investiq.dto.Dto.Candle;
import com.investiq.dto.Dto.QuoteView;
import com.investiq.entity.StockPrice;
import com.investiq.market.ChartData;
import com.investiq.market.MarketDataProvider;
import com.investiq.market.MarketDataProvider.MarketDataException;
import com.investiq.market.MarketDataService;
import com.investiq.repository.StockPriceRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class MarketDataServiceTest {
    private final MarketDataProvider provider = mock(MarketDataProvider.class);
    private final StockPriceRepository repo = mock(StockPriceRepository.class);
    private MarketDataService svc() { return new MarketDataService(provider, repo, 600); }

    private ChartData chart(double lastPrice, double... closes) {
        List<Candle> c = new java.util.ArrayList<>();
        for (int i = 0; i < closes.length; i++) c.add(new Candle(LocalDate.now().minusDays(closes.length - i), closes[i], closes[i], closes[i], closes[i], 1000));
        return new ChartData("RELIANCE.NS", "Reliance", "NSI", "INR", lastPrice, LocalDateTime.now(), null, null, c, "Test");
    }

    @Test void normalizesIndianSymbols() {
        assertEquals("RELIANCE.NS", MarketDataService.normalize(" reliance "));
        assertEquals("TCS.BO", MarketDataService.normalize("tcs.bo"));
        assertEquals("^NSEI", MarketDataService.normalize("^nsei"));
    }

    /** Regression: real Yahoo data had close=1341.5999755859375 and quoted price 1341.6 (float rounding), which produced a 0% day change. */
    @Test void dayChangeSurvivesFloatRounding() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenReturn(chart(1341.6, 1349.0999755859375, 1335.699951171875, 1341.5999755859375));
        QuoteView q = svc().quote("RELIANCE").orElseThrow();
        assertEquals(0, new BigDecimal("0.44").compareTo(q.changePct()), "got " + q.changePct());
        assertEquals("DELAYED", q.status());
    }

    @Test void latestCandleIsPreviousCloseWhenQuoteIsNewer() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenReturn(chart(110.0, 98.0, 100.0));
        assertEquals(0, new BigDecimal("10.00").compareTo(svc().quote("X").orElseThrow().changePct()));
    }

    @Test void secondCallIsServedFromCache() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenReturn(chart(100.0, 99.0, 100.0));
        MarketDataService s = svc();
        s.quote("A"); s.quote("a");
        verify(provider, times(1)).fetchChart(anyString(), anyString());
    }

    @Test void providerFailureFallsBackToStoredPriceMarkedStale() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenThrow(new MarketDataException("down", false));
        StockPrice p = new StockPrice();
        p.setSymbol("A.NS"); p.setPrice(new BigDecimal("50")); p.setPreviousClose(new BigDecimal("49")); p.setAsOf(LocalDateTime.now().minusDays(1)); p.setSource("Yahoo Finance");
        when(repo.findFirstBySymbolOrderByAsOfDesc("A.NS")).thenReturn(Optional.of(p));
        QuoteView q = svc().quote("A").orElseThrow();
        assertEquals("STALE", q.status());
        assertEquals(0, new BigDecimal("50").compareTo(q.price()));
    }

    @Test void noDataAnywhereMeansNoPrice() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenThrow(new MarketDataException("down", false));
        when(repo.findFirstBySymbolOrderByAsOfDesc(anyString())).thenReturn(Optional.empty());
        assertTrue(svc().quote("A").isEmpty());
    }

    @Test void rateLimitTriggersBackoffAndStopsHammeringProvider() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenThrow(new MarketDataException("429", true));
        when(repo.findFirstBySymbolOrderByAsOfDesc(anyString())).thenReturn(Optional.empty());
        MarketDataService s = svc();
        s.quote("A"); s.quote("B"); s.quote("C");
        verify(provider, times(1)).fetchChart(anyString(), anyString());
    }
}
