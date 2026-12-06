package com.investiq.service;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

/**
 * Rule-based financial sentiment classifier (lexicon + negation handling), inspired by the
 * Loughran-McDonald finance word lists but using a small curated subset. Score = (pos - neg) / (pos + neg),
 * range -1..1. Label: Positive if score >= 0.15, Negative if <= -0.15, otherwise Neutral.
 * Limitations: no context/sarcasm understanding; headlines with no lexicon hit are Neutral.
 */
@Component
public class SentimentAnalyzer {
    public static final String METHOD = "Lexicon rule-based (finance word list, negation-aware)";
    private static final Set<String> POS = Set.of("surge", "surges", "surged", "soar", "soars", "soared", "rally", "rallies", "rallied",
            "gain", "gains", "gained", "rise", "rises", "rose", "jump", "jumps", "jumped", "profit", "profits", "profitable",
            "growth", "grow", "grows", "grew", "beat", "beats", "record", "strong", "stronger", "upgrade", "upgrades", "upgraded",
            "outperform", "outperforms", "bullish", "boost", "boosts", "boosted", "recover", "recovers", "recovery", "expansion",
            "expand", "expands", "win", "wins", "won", "approval", "approved", "dividend", "buyback", "optimism", "optimistic",
            "improve", "improves", "improved", "robust", "positive", "high", "highs", "breakthrough", "upbeat", "top");
    private static final Set<String> NEG = Set.of("fall", "falls", "fell", "drop", "drops", "dropped", "plunge", "plunges", "plunged",
            "slump", "slumps", "slumped", "loss", "losses", "decline", "declines", "declined", "weak", "weaker", "downgrade",
            "downgrades", "downgraded", "underperform", "bearish", "cut", "cuts", "slash", "slashes", "miss", "misses", "missed",
            "fraud", "probe", "investigation", "lawsuit", "penalty", "fine", "fined", "default", "bankruptcy", "crisis", "crash",
            "selloff", "sell-off", "tumble", "tumbles", "tumbled", "concern", "concerns", "fear", "fears", "risk", "risks",
            "warning", "warns", "warned", "layoff", "layoffs", "recall", "negative", "lows", "low", "pressure", "ban", "banned",
            "scam", "debt", "worst", "sluggish", "disappoint", "disappoints", "disappointing");
    private static final Set<String> NEGATORS = Set.of("not", "no", "never", "without", "fails", "fail", "unlikely", "hardly");

    public record Result(String label, double score) {}

    public Result analyze(String title, String description) {
        String text = ((title == null ? "" : title) + " " + (description == null ? "" : description)).toLowerCase(Locale.ROOT);
        String[] tokens = Arrays.stream(text.split("[^a-z\\-]+")).filter(t -> !t.isEmpty()).toArray(String[]::new);
        int pos = 0, neg = 0;
        for (int i = 0; i < tokens.length; i++) {
            boolean negated = i > 0 && NEGATORS.contains(tokens[i - 1]) || i > 1 && NEGATORS.contains(tokens[i - 2]);
            if (POS.contains(tokens[i])) { if (negated) neg++; else pos++; }
            else if (NEG.contains(tokens[i])) { if (negated) pos++; else neg++; }
        }
        double score = (pos + neg) == 0 ? 0 : (double) (pos - neg) / (pos + neg);
        String label = score >= 0.15 ? "Positive" : score <= -0.15 ? "Negative" : "Neutral";
        return new Result(label, Math.round(score * 1000) / 1000.0);
    }
}
