package com.investiq.controller;

import com.investiq.config.AuthUser;
import com.investiq.dto.Dto.*;
import com.investiq.service.*;
import com.investiq.market.MarketDataService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api")
public class PortfolioController {
    private final PortfolioService portfolio;
    private final CsvImportService csv;
    public PortfolioController(PortfolioService portfolio, CsvImportService csv) { this.portfolio = portfolio; this.csv = csv; }

    @GetMapping("/portfolio/summary")
    public PortfolioSummary summary(@AuthenticationPrincipal AuthUser u) { return portfolio.summary(u.id()); }

    @PostMapping("/holdings") @ResponseStatus(HttpStatus.CREATED)
    public HoldingView add(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody HoldingRequest r) { return portfolio.add(u.id(), r); }

    @PutMapping("/holdings/{id}")
    public HoldingView update(@AuthenticationPrincipal AuthUser u, @PathVariable Long id, @Valid @RequestBody HoldingRequest r) { return portfolio.update(u.id(), id, r); }

    @DeleteMapping("/holdings/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) { portfolio.delete(u.id(), id); }

    @PostMapping(value = "/portfolio/import/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvPreview preview(@RequestParam("file") MultipartFile file) throws java.io.IOException { return csv.preview(file.getBytes()); }

    @PostMapping("/portfolio/import/confirm")
    public ImportReport confirm(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody ImportRequest r) { return portfolio.importRows(u.id(), r.rows()); }

    @GetMapping("/portfolio/report.csv")
    public ResponseEntity<byte[]> report(@AuthenticationPrincipal AuthUser u) {
        byte[] body = portfolio.reportCsv(u.id()).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=investiq-portfolio-report.csv")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8)).body(body);
    }
}
