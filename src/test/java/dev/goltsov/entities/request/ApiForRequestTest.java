package dev.goltsov.entities.request;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiForRequestTest {
    @Test
    void buildsEncodedUrlAndFormatsParams() {
        var api = new HackerNewsApi();
        Map<String, String> params = new java.util.LinkedHashMap<>();
        params.put("query", "spring boot");
        params.put("tags", "story");
        String url = api.buildUrl(params);
        assertTrue(url.startsWith("https://hn.algolia.com/api/v1/search?"));
        assertTrue(url.contains("spring+boot"));
        assertEquals("query=spring boot&tags=story", ApiForRequest.format(params));
        assertThrows(UnsupportedOperationException.class, () -> api.getVariables().put("x", "y"));
    }

    @Test
    void eachApiHasExpectedDomainAndDefaults() {
        assertTrue(new CoinGeckoApi().buildUrl(new CoinGeckoApi().getVariables()).contains("api.coingecko.com"));
        assertTrue(new OpenMeteoApi().buildUrl(new OpenMeteoApi().getVariables()).contains("api.open-meteo.com"));
        assertTrue(new HackerNewsApi().buildUrl(new HackerNewsApi().getVariables()).contains("hn.algolia.com"));
    }
}
