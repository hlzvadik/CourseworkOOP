package dev.goltsov;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.goltsov.entities.agregate.CoinGeckoSource;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.entities.agregate.HackerNewsSource;
import dev.goltsov.entities.agregate.OpenMeteoSource;
import dev.goltsov.entities.request.CoinGeckoApi;
import dev.goltsov.entities.request.HackerNewsApi;
import dev.goltsov.entities.request.OpenMeteoApi;
import dev.goltsov.http.HttpApiClient;
import dev.goltsov.http.HttpFetcher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class AppContext {

    @Bean
    public ObjectMapper createMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    @Bean
    public HttpApiClient createHttpApiClient() {
        return new HttpApiClient();
    }

    @Bean
    public HttpFetcher createHttpFetcher(HttpApiClient httpApiClient) {
        return new HttpFetcher(httpApiClient);
    }

    @Bean(name = "sources")
    public Map<String, DataSource<?>> createSources(HttpFetcher httpFetcher, ObjectMapper objectMapper) {
        Map<String, DataSource<?>> sources = new LinkedHashMap<>();
        register(sources, new OpenMeteoSource(httpFetcher, objectMapper, new OpenMeteoApi()));
        register(sources, new HackerNewsSource(httpFetcher, objectMapper, new HackerNewsApi()));
        register(sources, new CoinGeckoSource(httpFetcher, objectMapper, new CoinGeckoApi()));
        return sources;
    }

    @Bean(destroyMethod = "")
    public ScheduledThreadPoolExecutor createScheduledThreadPoolExecutor() {
        ScheduledThreadPoolExecutor scheduledThreadPoolExecutor = new ScheduledThreadPoolExecutor(1);
        scheduledThreadPoolExecutor.setRemoveOnCancelPolicy(true);
        scheduledThreadPoolExecutor.setKeepAliveTime(1, TimeUnit.SECONDS);
        scheduledThreadPoolExecutor.allowCoreThreadTimeOut(true);
        return scheduledThreadPoolExecutor;
    }

    private void register(Map<String, DataSource<?>> sources, DataSource<?> source) {
        sources.put(source.name(), source);
    }
}
