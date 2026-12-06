package com.investiq.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SentimentAnalyzerTest {
    private final SentimentAnalyzer a = new SentimentAnalyzer();

    @Test void positiveHeadline() { assertEquals("Positive", a.analyze("Company profit surges to record high", null).label()); }
    @Test void negativeHeadline() { assertEquals("Negative", a.analyze("Shares plunge after fraud probe", null).label()); }
    @Test void neutralWhenNoSignal() { assertEquals("Neutral", a.analyze("Company announces board meeting date", null).label()); }
    @Test void negationFlipsMeaning() {
        assertEquals("Negative", a.analyze("Shares did not gain", null).label());
        assertEquals("Negative", a.analyze("Company fails to gain", null).label());
    }
    @Test void mixedHeadlineIsNeutral() { assertEquals("Neutral", a.analyze("Gains offset by losses", null).label()); }
}
