package com.investiq.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.investiq.market.ChartData;
import com.investiq.market.GNewsProvider;
import com.investiq.market.MarketDataProvider;
import com.investiq.market.YahooFinanceProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProviderParsingTest {
    private final ObjectMapper om = new ObjectMapper();

    @Test void parsesYahooChartShape() throws Exception {
        String json = "{\"chart\":{\"result\":[{\"meta\":{\"regularMarketPrice\":105.5,\"regularMarketTime\":1700000000,\"currency\":\"INR\",\"exchangeName\":\"NSI\",\"longName\":\"Test Ltd\"},"
                + "\"timestamp\":[1699900000,1699986400,1700072800],\"indicators\":{\"quote\":[{\"open\":[1,2,3],\"high\":[2,3,4],\"low\":[1,1,2],\"close\":[100,null,105.5],\"volume\":[10,20,30]}]}}]}}";
        ChartData d = new YahooFinanceProvider().parse("TEST.NS", om.readTree(json));
        assertEquals(2, d.candles().size());           // null close skipped
        assertEquals(105.5, d.lastPrice());
        assertEquals("Test Ltd", d.companyName());
    }

    @Test void yahooErrorShapeThrows() {
        assertThrows(MarketDataProvider.MarketDataException.class,
                () -> new YahooFinanceProvider().parse("BAD.NS", om.readTree("{\"chart\":{\"result\":null,\"error\":{\"code\":\"Not Found\"}}}")));
    }

    @Test void parsesGNewsShape() throws Exception {
        String json = "{\"articles\":[{\"title\":\"Hello\",\"description\":\"d\",\"url\":\"https://x.test/a\",\"publishedAt\":\"2026-12-01T10:00:00Z\",\"source\":{\"name\":\"Src\"}}]}";
        var list = new GNewsProvider("k").parse(om.readTree(json));
        assertEquals(1, list.size());
        assertEquals("Src", list.get(0).source());
    }
}
