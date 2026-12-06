package com.investiq.service;

import static org.junit.jupiter.api.Assertions.*;
import com.investiq.market.NewsProvider;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class NewsRelevanceTest {
    private static NewsProvider.Article a(String t, String d) { return new NewsProvider.Article(t, d, "s", "u", LocalDateTime.now()); }

    @Test void matchesWholeCompanyNameOnly() {
        assertTrue(SentimentService.mentions(a("Reliance's Brylcreem expands", null), "reliance"));
        assertTrue(SentimentService.mentions(a("Stocks", "Shares of RELIANCE rose"), "reliance"));
        assertFalse(SentimentService.mentions(a("Israel talks", "moving towards defense self-reliance"), "reliance"));
        assertFalse(SentimentService.mentions(a("Unrelated", null), "reliance"));
    }

    @Test void genericQueryIsNotFiltered() {
        assertNull(SentimentService.relevanceTerm("Indian stock market"));
        assertEquals("reliance", SentimentService.relevanceTerm("Reliance Industries Limited"));
    }
}
