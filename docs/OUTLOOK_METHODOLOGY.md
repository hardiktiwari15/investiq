# Outlook methodology
Signals in -1..1, weighted by position size: trend (price vs SMA50, SMA20 vs SMA50), momentum (RSI14: >70 = -0.5, <30 = +0.5, else (RSI-50)/50), news sentiment (average lexicon score).
Composite = 0.45 trend + 0.20 momentum + 0.35 sentiment (0.65/0.35 without sentiment).
Scenario weights: bullish = 33.3 + 30c, bearish = 33.3 - 30c, neutral = remainder; volatility >= 30% moves 6 points from neutral to the tails, < 15% the reverse.
These are heuristic weights, NOT probabilities of return, and not investment advice.
