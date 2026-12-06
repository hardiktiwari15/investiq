package com.investiq.service;

import com.investiq.dto.Dto.*;
import com.investiq.entity.Portfolio;
import com.investiq.entity.StockHolding;
import com.investiq.entity.StockTransaction;
import com.investiq.exception.ResourceNotFoundException;
import com.investiq.market.MarketDataService;
import com.investiq.repository.PortfolioRepository;
import com.investiq.repository.StockHoldingRepository;
import com.investiq.repository.StockTransactionRepository;
import com.investiq.util.CsvParser;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class PortfolioService {
    private final PortfolioRepository portfolios;
    private final StockHoldingRepository holdings;
    private final StockTransactionRepository txRepo;
    private final MarketDataService market;
    private final Validator validator;

    public PortfolioService(PortfolioRepository portfolios, StockHoldingRepository holdings,
                            StockTransactionRepository txRepo, MarketDataService market, Validator validator) {
        this.portfolios = portfolios; this.holdings = holdings; this.txRepo = txRepo;
        this.market = market; this.validator = validator;
    }

    public Portfolio portfolioOf(Long userId) {
        return portfolios.findFirstByUserIdOrderByIdAsc(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio not found"));
    }

    public List<StockHolding> holdingsOf(Long userId) { return holdings.findByPortfolioId(portfolioOf(userId).getId()); }

    // ---------- CRUD ----------
    @Transactional
    public HoldingView add(Long userId, HoldingRequest req) {
        Portfolio p = portfolioOf(userId);
        StockHolding h = new StockHolding();
        h.setPortfolio(p);
        apply(h, req);
        h = holdings.save(h);
        logTx(p, h, "BUY");
        return view(h, market.quote(h.getSymbol()).orElse(null));
    }

    @Transactional
    public HoldingView update(Long userId, Long id, HoldingRequest req) {
        StockHolding h = owned(userId, id);
        apply(h, req);
        h = holdings.save(h);
        logTx(h.getPortfolio(), h, "ADJUST");
        return view(h, market.quote(h.getSymbol()).orElse(null));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        StockHolding h = owned(userId, id);
        logTx(h.getPortfolio(), h, "REMOVE");
        holdings.delete(h);
    }

    private StockHolding owned(Long userId, Long id) {
        return holdings.findByIdAndPortfolioUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Holding not found"));
    }

    private void apply(StockHolding h, HoldingRequest r) {
        h.setSymbol(r.symbol().trim().toUpperCase(Locale.ROOT));
        h.setCompanyName(blankToNull(r.companyName()));
        h.setQuantity(r.quantity());
        h.setAvgBuyPrice(r.avgBuyPrice());
        h.setPurchaseDate(r.purchaseDate());
        h.setSector(blankToNull(r.sector()));
    }

    private void logTx(Portfolio p, StockHolding h, String type) {
        StockTransaction t = new StockTransaction();
        t.setPortfolio(p); t.setSymbol(h.getSymbol()); t.setType(type);
        t.setQuantity(h.getQuantity()); t.setPrice(h.getAvgBuyPrice()); t.setTxDate(LocalDate.now());
        txRepo.save(t);
    }

    // ---------- Valuation ----------
    public PortfolioSummary summary(Long userId) {
        List<StockHolding> list = holdingsOf(userId);
        Map<String, QuoteView> quotes = new HashMap<>();
        for (StockHolding h : list) {
            quotes.computeIfAbsent(h.getSymbol(), s -> market.quote(s).orElse(null));
        }
        List<HoldingView> views = list.stream().map(h -> view(h, quotes.get(h.getSymbol()))).toList();
        return summarize(views);
    }

    /** Pure calculation, unit-tested. P/L and return use only holdings that have a price. */
    public static PortfolioSummary summarize(List<HoldingView> views) {
        BigDecimal totalInvested = BigDecimal.ZERO, pricedInvested = BigDecimal.ZERO, value = BigDecimal.ZERO;
        int priced = 0;
        LocalDateTime oldest = null;
        boolean anyStale = false;
        for (HoldingView v : views) {
            totalInvested = totalInvested.add(v.invested());
            if (v.currentValue() != null) {
                priced++;
                pricedInvested = pricedInvested.add(v.invested());
                value = value.add(v.currentValue());
                if (v.priceAsOf() != null && (oldest == null || v.priceAsOf().isBefore(oldest))) oldest = v.priceAsOf();
                if ("STALE".equals(v.priceStatus())) anyStale = true;
            }
        }
        BigDecimal pl = priced == 0 ? null : value.subtract(pricedInvested);
        BigDecimal ret = pricedInvested.signum() == 0 || pl == null ? null
                : pl.divide(pricedInvested, 6, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
        int unpriced = views.size() - priced;
        String note = "Prices are delayed market data, not live quotes.";
        if (anyStale) note += " Some prices are the last stored values because the data provider was unavailable.";
        if (unpriced > 0) note += " " + unpriced + " holding(s) have no price and are excluded from value and return.";
        return new PortfolioSummary(totalInvested.setScale(2, RoundingMode.HALF_UP),
                priced == 0 ? null : value.setScale(2, RoundingMode.HALF_UP),
                pl == null ? null : pl.setScale(2, RoundingMode.HALF_UP), ret, views.size(), priced, unpriced, oldest, note, views);
    }

    public static HoldingView view(StockHolding h, QuoteView q) {
        BigDecimal invested = h.getQuantity().multiply(h.getAvgBuyPrice()).setScale(2, RoundingMode.HALF_UP);
        if (q == null || q.price() == null) {
            return new HoldingView(h.getId(), h.getSymbol(), h.getCompanyName(), com.investiq.util.SectorMap.resolve(h.getSector(), h.getSymbol()), h.getQuantity(), h.getAvgBuyPrice(),
                    h.getPurchaseDate(), invested, null, null, null, null, null, null, "UNAVAILABLE");
        }
        BigDecimal cv = h.getQuantity().multiply(q.price()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal pl = cv.subtract(invested);
        BigDecimal ret = invested.signum() == 0 ? null
                : pl.divide(invested, 6, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(2, RoundingMode.HALF_UP);
        return new HoldingView(h.getId(), h.getSymbol(), h.getCompanyName() != null ? h.getCompanyName() : q.companyName(),
                com.investiq.util.SectorMap.resolve(h.getSector(), h.getSymbol()), h.getQuantity(), h.getAvgBuyPrice(), h.getPurchaseDate(), invested,
                q.price(), cv, pl, ret, q.changePct(), q.asOf(), q.status());
    }

    // ---------- CSV ----------
    @Transactional
    public ImportReport importRows(Long userId, List<HoldingRequest> rows) {
        Portfolio p = portfolioOf(userId);
        int imported = 0, rejected = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            HoldingRequest r = rows.get(i);
            Set<ConstraintViolation<HoldingRequest>> v = validator.validate(r);
            if (!v.isEmpty()) {
                rejected++;
                errors.add("Row " + (i + 1) + ": " + v.stream().map(ConstraintViolation::getMessage).sorted().reduce((a, b) -> a + "; " + b).orElse("invalid"));
                continue;
            }
            StockHolding h = new StockHolding();
            h.setPortfolio(p);
            apply(h, r);
            h = holdings.save(h);
            logTx(p, h, "BUY");
            imported++;
        }
        return new ImportReport(imported, rejected, errors);
    }

    public String reportCsv(Long userId) {
        PortfolioSummary s = summary(userId);
        StringBuilder sb = new StringBuilder("symbol,company_name,sector,quantity,avg_buy_price,purchase_date,invested,current_price,current_value,profit_loss,return_pct,price_status\n");
        for (HoldingView h : s.holdings()) {
            sb.append(String.join(",", CsvParser.escape(h.symbol()), CsvParser.escape(h.companyName()), CsvParser.escape(h.sector()),
                    str(h.quantity()), str(h.avgBuyPrice()), String.valueOf(h.purchaseDate()), str(h.invested()), str(h.currentPrice()),
                    str(h.currentValue()), str(h.profitLoss()), str(h.returnPct()), h.priceStatus())).append('\n');
        }
        sb.append('\n').append("Total investment,").append(str(s.totalInvestment())).append('\n')
          .append("Current value,").append(str(s.currentValue())).append('\n')
          .append("Profit/Loss,").append(str(s.profitLoss())).append('\n')
          .append("Return %,").append(str(s.returnPct())).append('\n')
          .append("Note,").append(CsvParser.escape(s.priceNote())).append('\n')
          .append("Generated at (server time),").append(LocalDateTime.now()).append('\n');
        return sb.toString();
    }

    private static String str(BigDecimal v) { return v == null ? "" : v.stripTrailingZeros().toPlainString(); }
    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
}
