# Risk methodology
Score (0-100, higher = riskier) = weighted sum of four sub-scores (weights re-normalised if price history is missing):

| Component | Weight | Sub-score |
|---|---|---|
| Stock concentration | 30% | 100 x (10 - min(effN,10)) / 9, effN = 1 / sum(w_i^2) |
| Sector concentration | 20% | 100 x (6 - min(effS,6)) / 5, effS = 1 / sum(sectorWeight^2) |
| Volatility | 30% | min(100, annualised vol / 40% x 100) |
| Max drawdown | 20% | min(100, max drawdown / 40% x 100) |

Volatility = stdev(daily returns of the constant-weight portfolio) x sqrt(252), over ~1 year of delayed daily closes.
Risk contribution of stock i = w_i x cov(r_i, r_p) / var(r_p). Beta = cov(r_p, r_NIFTY50) / var(r_NIFTY50).
Categories: <35 Low, 35-64 Moderate, >=65 High. Thresholds are policy choices, not market constants.
Past behaviour only; not a prediction.
