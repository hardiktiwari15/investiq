package com.investiq.service;

import com.investiq.dto.Dto.CsvPreview;
import com.investiq.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class CsvImportServiceTest {
    private final CsvImportService svc = new CsvImportService();
    private CsvPreview run(String csv) { return svc.preview(csv.getBytes(StandardCharsets.UTF_8)); }

    @Test void parsesValidRows() {
        CsvPreview p = run("symbol,company_name,quantity,avg_buy_price,purchase_date,sector\nreliance,Reliance Industries,10,2500.50,2024-01-15,Energy\n");
        assertEquals(1, p.validCount()); assertEquals(0, p.invalidCount());
        assertEquals("RELIANCE", p.rows().get(0).data().symbol());
    }
    @Test void reportsMissingColumns() {
        CsvPreview p = run("symbol,quantity\nTCS,5\n");
        assertTrue(p.missingColumns().containsAll(java.util.List.of("avg_buy_price", "purchase_date")));
        assertTrue(p.rows().isEmpty());
    }
    @Test void flagsInvalidRowsWithReasons() {
        CsvPreview p = run("symbol,quantity,avg_buy_price,purchase_date\nTCS,-5,100,2024-01-01\nINFY,abc,100,2024-01-01\n,5,100,2024-01-01\nHDFC,5,100,31-31-2024\nITC,5,100,2999-01-01\nSBIN,5,100,2024-01-01\n");
        assertEquals(1, p.validCount()); assertEquals(5, p.invalidCount());
        assertTrue(p.rows().get(0).errors().get(0).contains("quantity"));
        assertTrue(p.rows().get(1).errors().get(0).contains("not a number"));
    }
    @Test void acceptsAlternativeDateFormatsAndQuotedCells() {
        CsvPreview p = run("Symbol,Quantity,Avg Buy Price,Purchase Date,Company Name\n\"TCS\",\"1,000\",3500,15/03/2023,\"Tata, Consultancy\"\n");
        assertEquals(1, p.validCount());
        assertEquals("Tata, Consultancy", p.rows().get(0).data().companyName());
    }
    @Test void rejectsEmptyFile() { assertThrows(BadRequestException.class, () -> run("")); }
    @Test void ignoresBlankLines() {
        assertEquals(1, run("symbol,quantity,avg_buy_price,purchase_date\n\nTCS,1,1,2024-01-01\n\n").validCount());
    }
}
