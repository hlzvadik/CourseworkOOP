package dev.goltsov.service;

import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.exception.InvalidRequestException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DataService {

    private final PollingService pollingService;
    private final Map<String, DataSource<?>> sources;

    public DataService(PollingService pollingService, @Qualifier("sources") Map<String, DataSource<?>> sources) {
        this.pollingService = pollingService;
        this.sources = sources;
    }

    public List<AggregatedRecord> read(String source) {
        if (source != null && !sources.containsKey(source)) {
            throw new InvalidRequestException("Sources must be between: " + sources.keySet());
        }
        List<AggregatedRecord> all = pollingService.getStorage().readAll();
        if (source == null) {
            return all;
        }
        return all.stream().filter(r -> r.source().equals(source)).toList();
    }
}
