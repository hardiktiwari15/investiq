package com.investiq.market;

import static org.junit.jupiter.api.Assertions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class StockSearchParseTest {
    @Test void keepsIndianEquitiesPrefersNseAndDropsOthers() throws Exception {
        String json = "{\"quotes\":[" +
            "{\"symbol\":\"TCS.BO\",\"quoteType\":\"EQUITY\",\"longname\":\"Tata Consultancy Services Limited\"}," +
            "{\"symbol\":\"TCS.NS\",\"quoteType\":\"EQUITY\",\"longname\":\"Tata Consultancy Services Limited\",\"sectorDisp\":\"Technology\"}," +
            "{\"symbol\":\"TCS.TO\",\"quoteType\":\"EQUITY\",\"longname\":\"TECSYS Inc.\"}," +
            "{\"symbol\":\"TATA-FUND\",\"quoteType\":\"MUTUALFUND\",\"longname\":\"Some fund\"}]}";
        var hits = StockSearchService.parse(new ObjectMapper().readTree(json));
        assertEquals(1, hits.size());
        assertEquals("TCS", hits.get(0).symbol());
        assertEquals("NSE", hits.get(0).exchange());
        assertEquals("Technology", hits.get(0).sector());
    }
}
