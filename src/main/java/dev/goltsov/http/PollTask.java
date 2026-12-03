package dev.goltsov.http;

import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.entities.request.ApiForRequest;
import dev.goltsov.properties.WriteType;
import dev.goltsov.storage.Storage;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

@Slf4j
public class PollTask implements Runnable {

    private final DataSource<?> dataSource;
    private final Map<String, String> params;
    private final Storage storage;

    public PollTask(DataSource<?> dataSource, Map<String, String> params, Storage storage) {
        this.dataSource = dataSource;
        this.params = params;
        this.storage = storage;
    }

    @Override
    public void run() {
        String p = ApiForRequest.format(params);
        log.info("[START] - name: {} - params: {}", dataSource.name(), p);
        try {
            List<AggregatedRecord> aggregatedRecords = dataSource.fetch(params);
            storage.save(aggregatedRecords, WriteType.APPEND);
            log.info("[END] - name: {} - params: {} - OK: count records: {}", dataSource.name(), p, aggregatedRecords.size());
        } catch (Exception e) {
             log.error("[END] - name: {} - params: {} - ERROR: {}", dataSource.name(), p, e.getMessage());
        }
    }
}
