package dev.goltsov.entities.agregate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.goltsov.entities.request.CoinGeckoApi;
import dev.goltsov.entities.request.HackerNewsApi;
import dev.goltsov.entities.request.OpenMeteoApi;
import dev.goltsov.exception.ApiException;
import dev.goltsov.http.HttpFetcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataSourceTest {
    @Mock
    HttpFetcher http;
    ObjectMapper mapper;

    @BeforeEach
    void setup() {
        mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Test
    void parsesAndMapsWeatherResponse() {
        var source = new OpenMeteoSource(http, mapper, new OpenMeteoApi());
        var result = source.map(source.parse("""
                {"current":{"time":"2026-01-02T03:04:00","temperature_2m":-2.5,"wind_speed_10m":4.2,"relative_humidity_2m":80}}
                """), Map.of("latitude", "1", "longitude", "2"));
        assertEquals("weather", result.get(0).source());
        assertEquals("-2.5", result.get(0).values().get("temperature"));
        assertEquals("80", result.get(0).values().get("humidity"));
    }

    @Test
    void rejectsWeatherWithoutCurrent() {
        var source = new OpenMeteoSource(http, mapper, new OpenMeteoApi());
        assertThrows(ApiException.class, () -> source.map(source.parse("{}"), Map.of()));
        assertThrows(ApiException.class, () -> source.parse("not-json"));
    }

    @Test
    void parsesAndMapsCryptoResponse() {
        var source = new CoinGeckoSource(http, mapper, new CoinGeckoApi());
        var result = source.map(source.parse("""
                [{"name":"Bitcoin","current_price":123.45,"market_cap":1000,"price_change_percentage_24h":1.2,"last_updated":"2026-01-02T03:04:05Z"}]
                """), Map.of("vs_currency", "usd"));
        assertEquals(1, result.size());
        assertEquals("Bitcoin", result.get(0).values().get("coin"));
        assertEquals("123.45", result.get(0).values().get("price"));
        assertEquals("1000", result.get(0).values().get("marketCap"));
    }

    @Test
    void rejectsEmptyCryptoAndMalformedJson() {
        var source = new CoinGeckoSource(http, mapper, new CoinGeckoApi());
        assertThrows(ApiException.class, () -> source.parse("{}"));
        assertThrows(ApiException.class, () -> source.parse("{"));
    }

    @Test
    void parsesAndMapsHackerNewsResponse() {
        var source = new HackerNewsSource(http, mapper, new HackerNewsApi());
        var result = source.map(source.parse("""
                {"hits":[{"created_at":"2026-01-02T03:04:05Z","title":"Java","author":"alice","points":7,"num_comments":2}]}
                """), Map.of("query", "java"));
        assertEquals("hackernews", result.get(0).source());
        assertEquals("Java", result.get(0).values().get("title"));
        assertEquals("alice", result.get(0).values().get("author"));
        assertEquals("7", result.get(0).values().get("points"));
    }

    @Test
    void rejectsHackerNewsWithoutHitsAndBadJson() {
        var source = new HackerNewsSource(http, mapper, new HackerNewsApi());
        assertThrows(ApiException.class, () -> source.map(source.parse("{}"), Map.of()));
        assertThrows(ApiException.class, () -> source.parse("invalid"));
    }

    @Test
    void fetchUsesMockedHttpClientAndOverridesDefaults() {
        var source = new OpenMeteoSource(http, mapper, new OpenMeteoApi());
        when(http.get(anyString())).thenReturn("{\"current\":{\"time\":\"2026-01-02T03:04:00\",\"temperature_2m\":1,\"wind_speed_10m\":2,\"relative_humidity_2m\":3}}");
        var records = source.fetch(Map.of("latitude", "10", "longitude", "20"));
        assertEquals(1, records.size());
        verify(http).get(contains("latitude=10"));
    }
}
