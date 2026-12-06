package com.investiq.service;

import com.investiq.dto.Dto.CsvPreview;
import com.investiq.dto.Dto.CsvRowPreview;
import com.investiq.dto.Dto.HoldingRequest;
import com.investiq.exception.BadRequestException;
import com.investiq.util.CsvParser;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Parses and validates portfolio CSV files. Required columns: symbol, quantity, avg_buy_price, purchase_date.
 * Optional: company_name, sector. Dates: yyyy-MM-dd, dd-MM-yyyy or dd/MM/yyyy.
 */
@Service
public class CsvImportService {
    public static final int MAX_ROWS = 1000;
    static final List<String> REQUIRED = List.of("symbol", "quantity", "avg_buy_price", "purchase_date");
    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("yyyy-MM-dd"), DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy"));

    public CsvPreview preview(byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8);
        List<List<String>> rows = CsvParser.parse(text);
        if (rows.isEmpty()) throw new BadRequestException("The CSV file is empty");
        if (rows.size() - 1 > MAX_ROWS) throw new BadRequestException("CSV has more than " + MAX_ROWS + " rows");

        Map<String, Integer> idx = new HashMap<>();
        List<String> header = rows.get(0);
        for (int i = 0; i < header.size(); i++) {
            idx.putIfAbsent(header.get(i).trim().toLowerCase(Locale.ROOT).replace(' ', '_'), i);
        }
        List<String> missing = REQUIRED.stream().filter(c -> !idx.containsKey(c)).toList();
        if (!missing.isEmpty()) return new CsvPreview(missing, 0, 0, List.of());

        List<CsvRowPreview> out = new ArrayList<>();
        int valid = 0, invalid = 0;
        for (int r = 1; r < rows.size(); r++) {
            List<String> cells = rows.get(r);
            List<String> errors = new ArrayList<>();
            String symbol = cell(cells, idx.get("symbol"));
            BigDecimal qty = decimal(cell(cells, idx.get("quantity")), "quantity", errors);
            BigDecimal price = decimal(cell(cells, idx.get("avg_buy_price")), "avg_buy_price", errors);
            LocalDate date = date(cell(cells, idx.get("purchase_date")), errors);
            if (symbol.isBlank()) errors.add("symbol is required");
            else if (!symbol.matches("[A-Za-z0-9&\\-\\.\\^]{1,30}")) errors.add("symbol contains invalid characters");
            if (qty != null && qty.signum() <= 0) errors.add("quantity must be greater than 0");
            if (price != null && price.signum() <= 0) errors.add("avg_buy_price must be greater than 0");
            if (date != null && date.isAfter(LocalDate.now())) errors.add("purchase_date cannot be in the future");
            String company = idx.containsKey("company_name") ? cell(cells, idx.get("company_name")) : "";
            String sector = idx.containsKey("sector") ? cell(cells, idx.get("sector")) : "";
            if (company.length() > 160) errors.add("company_name is too long");
            if (sector.length() > 80) errors.add("sector is too long");

            HoldingRequest data = errors.isEmpty() ? new HoldingRequest(symbol.toUpperCase(Locale.ROOT),
                    company.isBlank() ? null : company, qty, price, date, sector.isBlank() ? null : sector) : null;
            if (errors.isEmpty()) valid++; else invalid++;
            out.add(new CsvRowPreview(r + 1, errors.isEmpty(), errors, data));
        }
        return new CsvPreview(List.of(), valid, invalid, out);
    }

    private static String cell(List<String> cells, Integer i) {
        return i == null || i >= cells.size() ? "" : cells.get(i).trim();
    }

    private static BigDecimal decimal(String v, String field, List<String> errors) {
        if (v.isBlank()) { errors.add(field + " is required"); return null; }
        try { return new BigDecimal(v.replace(",", "")); }
        catch (NumberFormatException e) { errors.add(field + " is not a number"); return null; }
    }

    private static LocalDate date(String v, List<String> errors) {
        if (v.isBlank()) { errors.add("purchase_date is required"); return null; }
        for (DateTimeFormatter f : DATE_FORMATS) {
            try { return LocalDate.parse(v, f); } catch (DateTimeParseException ignored) {}
        }
        errors.add("purchase_date must be yyyy-MM-dd, dd-MM-yyyy or dd/MM/yyyy");
        return null;
    }
}
