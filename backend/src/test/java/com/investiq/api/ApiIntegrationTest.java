package com.investiq.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.investiq.TestData;
import com.investiq.market.MarketDataProvider;
import com.investiq.market.NewsProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper om;
    @MockBean MarketDataProvider provider;
    @MockBean NewsProvider news;

    @BeforeEach
    void stubProviders() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenAnswer(i -> {
            String s = i.getArgument(0);
            return TestData.chart(s, 100 + Math.abs(s.hashCode() % 900), 300, 0.0006, 0.012, s.hashCode());
        });
        when(news.isConfigured()).thenReturn(true);
        when(news.search(anyString(), anyInt())).thenReturn(List.of(
                new NewsProvider.Article("Reliance profit surges to record", "Strong growth", "TestWire", "https://news.test/" + UUID.randomUUID(), LocalDateTime.now().minusHours(2)),
                new NewsProvider.Article("Reliance shares plunge on fraud probe", null, "TestWire", "https://news.test/" + UUID.randomUUID(), LocalDateTime.now().minusHours(3))));
    }

    private String register(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"fullName\":\"Test User\"}"))
                .andExpect(status().isCreated()).andReturn();
        return om.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private String holdingJson(String symbol, String sector) {
        return "{\"symbol\":\"" + symbol + "\",\"companyName\":\"" + symbol + " Ltd\",\"quantity\":10,\"avgBuyPrice\":100,\"purchaseDate\":\"2024-01-15\",\"sector\":\"" + sector + "\"}";
    }

    @Test void protectedRoutesRequireToken() throws Exception {
        mvc.perform(get("/api/portfolio/summary")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard").header("Authorization", "Bearer garbage")).andExpect(status().isUnauthorized());
    }

    @Test void registerLoginAndProfile() throws Exception {
        String email = "u" + UUID.randomUUID() + "@test.com";
        register(email);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"fullName\":\"X\"}")).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}")).andExpect(status().isUnauthorized());
        MvcResult ok = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}")).andExpect(status().isOk()).andReturn();
        String token = om.readTree(ok.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test void validationErrorsReturn400() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"not-an-email\",\"password\":\"short\",\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists());
    }

    @Test void portfolioCrudAndCalculations() throws Exception {
        String t = "Bearer " + register("p" + UUID.randomUUID() + "@test.com");
        MvcResult add = mvc.perform(post("/api/holdings").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content(holdingJson("RELIANCE", "Energy"))).andExpect(status().isCreated()).andExpect(jsonPath("$.invested").value(1000.0)).andReturn();
        long id = om.readTree(add.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/holdings").header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content("{\"symbol\":\"X\",\"quantity\":-1,\"avgBuyPrice\":0,\"purchaseDate\":\"2999-01-01\"}")).andExpect(status().isBadRequest());

        mvc.perform(put("/api/holdings/" + id).header("Authorization", t).contentType(MediaType.APPLICATION_JSON)
                .content(holdingJson("RELIANCE", "Energy").replace("\"quantity\":10", "\"quantity\":20"))).andExpect(status().isOk()).andExpect(jsonPath("$.invested").value(2000.0));

        MvcResult sum = mvc.perform(get("/api/portfolio/summary").header("Authorization", t)).andExpect(status().isOk())
                .andExpect(jsonPath("$.stockCount").value(1)).andExpect(jsonPath("$.totalInvestment").value(2000.0)).andReturn();
        JsonNode s = om.readTree(sum.getResponse().getContentAsString());
        double price = s.get("holdings").get(0).get("currentPrice").asDouble();
        assertEquals(20 * price, s.get("currentValue").asDouble(), 0.05);
        assertTrue(s.get("priceNote").asText().contains("delayed"));

        mvc.perform(get("/api/portfolio/report.csv").header("Authorization", t)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("RELIANCE")));
        mvc.perform(delete("/api/holdings/" + id).header("Authorization", t)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/holdings/" + id).header("Authorization", t)).andExpect(status().isNotFound());
    }

    @Test void usersCannotAccessEachOthersData() throws Exception {
        String a = "Bearer " + register("a" + UUID.randomUUID() + "@test.com");
        String b = "Bearer " + register("b" + UUID.randomUUID() + "@test.com");
        MvcResult add = mvc.perform(post("/api/holdings").header("Authorization", a).contentType(MediaType.APPLICATION_JSON)
                .content(holdingJson("TCS", "IT"))).andReturn();
        long id = om.readTree(add.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(delete("/api/holdings/" + id).header("Authorization", b)).andExpect(status().isNotFound());
        mvc.perform(put("/api/holdings/" + id).header("Authorization", b).contentType(MediaType.APPLICATION_JSON).content(holdingJson("TCS", "IT"))).andExpect(status().isNotFound());
        mvc.perform(get("/api/portfolio/summary").header("Authorization", b)).andExpect(jsonPath("$.stockCount").value(0));
    }

    @Test void csvPreviewConfirmFlow() throws Exception {
        String t = "Bearer " + register("c" + UUID.randomUUID() + "@test.com");
        String csv = "symbol,company_name,quantity,avg_buy_price,purchase_date,sector\nINFY,Infosys,5,1500,2024-02-01,IT\nBAD,Bad Co,-1,10,2024-02-01,IT\n";
        MvcResult pv = mvc.perform(multipart("/api/portfolio/import/preview").file(new MockMultipartFile("file", "p.csv", "text/csv", csv.getBytes())).header("Authorization", t))
                .andExpect(status().isOk()).andExpect(jsonPath("$.validCount").value(1)).andExpect(jsonPath("$.invalidCount").value(1)).andReturn();
        JsonNode rows = om.readTree(pv.getResponse().getContentAsString()).get("rows");
        String body = "{\"rows\":[" + rows.get(0).get("data").toString() + ",{\"symbol\":\"EVIL\",\"quantity\":-5,\"avgBuyPrice\":1,\"purchaseDate\":\"2024-01-01\"}]}";
        mvc.perform(post("/api/portfolio/import/confirm").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.imported").value(1)).andExpect(jsonPath("$.rejected").value(1));
        mvc.perform(get("/api/portfolio/summary").header("Authorization", t)).andExpect(jsonPath("$.stockCount").value(1));
    }

    @Test void dashboardRiskSentimentOutlookWatchlistAlertsScanner() throws Exception {
        String t = "Bearer " + register("d" + UUID.randomUUID() + "@test.com");
        for (String[] h : new String[][]{{"RELIANCE", "Energy"}, {"TCS", "IT"}, {"HDFCBANK", "Banks"}})
            mvc.perform(post("/api/holdings").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(holdingJson(h[0], h[1]))).andExpect(status().isCreated());

        MvcResult d = mvc.perform(get("/api/dashboard").header("Authorization", t)).andExpect(status().isOk())
                .andExpect(jsonPath("$.allocation.length()").value(3)).andExpect(jsonPath("$.risk.score").isNumber())
                .andExpect(jsonPath("$.performance").isArray()).andReturn();
        assertTrue(om.readTree(d.getResponse().getContentAsString()).get("performance").size() > 10);

        mvc.perform(get("/api/risk").header("Authorization", t)).andExpect(status().isOk()).andExpect(jsonPath("$.components.length()").value(4));
        mvc.perform(get("/api/sentiment").header("Authorization", t)).andExpect(status().isOk())
                .andExpect(jsonPath("$.distribution.Positive").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.distribution.Negative").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/outlook").header("Authorization", t)).andExpect(status().isOk()).andExpect(jsonPath("$.scenarios.length()").value(3));

        mvc.perform(post("/api/watchlist").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content("{\"symbol\":\"ITC\",\"targetPrice\":500}")).andExpect(status().isCreated());
        mvc.perform(post("/api/watchlist").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content("{\"symbol\":\"itc\"}")).andExpect(status().isConflict());
        mvc.perform(get("/api/watchlist").header("Authorization", t)).andExpect(jsonPath("$[0].symbol").value("ITC")).andExpect(jsonPath("$[0].distanceToTargetPct").isNumber());

        mvc.perform(post("/api/alerts").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content("{\"symbol\":\"TCS\",\"targetPrice\":1,\"direction\":\"ABOVE\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/alerts").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content("{\"symbol\":\"TCS\",\"targetPrice\":1,\"direction\":\"SIDEWAYS\"}")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/alerts/evaluate").header("Authorization", t)).andExpect(status().isOk());
        mvc.perform(get("/api/notifications").header("Authorization", t)).andExpect(jsonPath("$[?(@.type=='PRICE_ALERT')]").isNotEmpty());

        mvc.perform(post("/api/scanner").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content("{\"rsiMin\":0,\"rsiMax\":100}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.rows.length()").value(4)).andExpect(jsonPath("$.universe").value("Your holdings and watchlist"));
    }

    @Test void providerFailureDoesNotFabricatePrices() throws Exception {
        when(provider.fetchChart(anyString(), anyString())).thenThrow(new MarketDataProvider.MarketDataException("down", false));
        String t = "Bearer " + register("f" + UUID.randomUUID() + "@test.com");
        mvc.perform(post("/api/holdings").header("Authorization", t).contentType(MediaType.APPLICATION_JSON).content(holdingJson("NOPRICE", "IT"))).andExpect(status().isCreated());
        mvc.perform(get("/api/portfolio/summary").header("Authorization", t)).andExpect(status().isOk())
                .andExpect(jsonPath("$.holdings[0].currentPrice").doesNotExist()).andExpect(jsonPath("$.holdings[0].priceStatus").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.currentValue").doesNotExist());
        mvc.perform(get("/api/market/quote/NOPRICE").header("Authorization", t)).andExpect(status().isServiceUnavailable());
    }

    @Test void newsNotConfiguredIsReportedHonestly() throws Exception {
        when(news.isConfigured()).thenReturn(false);
        when(news.search(anyString(), anyInt())).thenThrow(new NewsProvider.NewsException("not configured"));
        String t = "Bearer " + register("n" + UUID.randomUUID() + "@test.com");
        mvc.perform(get("/api/sentiment?q=nothingcachedxyz").header("Authorization", t)).andExpect(status().isOk())
                .andExpect(jsonPath("$.articles.length()").value(0)).andExpect(jsonPath("$.warning").value(org.hamcrest.Matchers.containsString("not configured")));
    }
}
