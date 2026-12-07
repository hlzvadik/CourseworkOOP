package dev.goltsov.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.exception.InvalidRequestException;
import dev.goltsov.exception.PollingAlreadyRunningException;
import dev.goltsov.http.PollTask;
import dev.goltsov.http.PollingScheduler;
import dev.goltsov.entities.dto.StatusDto;
import dev.goltsov.properties.PollProperties;
import dev.goltsov.properties.WriteType;
import dev.goltsov.storage.Storage;
import dev.goltsov.storage.StorgeFactory;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class PollingService {

    private final PollProperties basePollProperties;

    private final AtomicBoolean running = new AtomicBoolean(false);
    @Getter
    private volatile Map<DataSource<?>, List<Map<String, String>>> activeSources = Map.of();
    @Getter
    private volatile Storage storage;
    private volatile Integer n;
    private volatile Integer t;

    private final PollingScheduler pollingScheduler;
    private final Map<String, DataSource<?>> sources;
    private final StorgeFactory storgeFactory;
    private final ObjectMapper objectMapper;

    public PollingService(PollingScheduler pollingScheduler, @Qualifier("sources") Map<String, DataSource<?>> sources, PollProperties basePollProperties, StorgeFactory storgeFactory, ObjectMapper objectMapper) {
        this.pollingScheduler = pollingScheduler;
        this.sources = sources;
        this.basePollProperties = basePollProperties;
        this.storgeFactory = storgeFactory;
        this.objectMapper = objectMapper;
        this.storage = storgeFactory.create(basePollProperties, basePollProperties.getPath(), objectMapper);
    }

    public void start(PollProperties pollProperties) {
        if (pollProperties == null) {
            pollProperties = new PollProperties(null, null, null, null, null, null);
        }
        pollProperties = new PollProperties(
                pollProperties.n() != null ? pollProperties.n() : basePollProperties.n(),
                pollProperties.t() != null ? pollProperties.t() : basePollProperties.t(),
                pollProperties.fileType() != null ? pollProperties.fileType() : basePollProperties.fileType(),
                pollProperties.outputFileName() != null ? pollProperties.outputFileName() : basePollProperties.outputFileName(),
                pollProperties.writeType() != null ? pollProperties.writeType() : basePollProperties.writeType(),
                pollProperties.apiVariables() != null && !pollProperties.apiVariables().isEmpty()
                        ? pollProperties.apiVariables() : basePollProperties.apiVariables()
        );

        if (pollProperties.n() < 1) throw new InvalidRequestException("Count thread must greater or equals 1");
        if (pollProperties.t() < 0) throw new InvalidRequestException("Time of delay must greater or equals 0");

        Map<DataSource<?>, List<Map<String, String>>> newSources = new LinkedHashMap<>();
        for (Map.Entry<String, List<Map<String, String>>> source : pollProperties.apiVariables().entrySet()) {
            if (!sources.containsKey(source.getKey()))
                throw new InvalidRequestException("Sources must be between: " + sources.keySet());
            List<Map<String, String>> sets = source.getValue();
            if (sets == null || sets.isEmpty()) sets = pollProperties.apiVariables().get(source.getKey());
            if (sets == null || sets.isEmpty())
                throw new InvalidRequestException("No parameter sets for source: " + source.getKey());
            if (pollProperties.t() != 0) {
                sets = new HashSet<>(sets).stream().toList();
            }
            newSources.put(sources.get(source.getKey()), sets);
        }

        if (!running.compareAndSet(false, true)) throw new PollingAlreadyRunningException("Already started");
        storage = storgeFactory.create(pollProperties, pollProperties.getPath(), objectMapper);
        if (pollProperties.writeType() == WriteType.NEW) {
            storage.save(List.of(), WriteType.NEW);
        }

        List<PollTask> pollTasks = new ArrayList<>();
        for (Map.Entry<DataSource<?>, List<Map<String, String>>> source : newSources.entrySet()) {
            for (Map<String, String> variables : source.getValue()) {
                pollTasks.add(new PollTask(source.getKey(), variables, storage));
            }
        }

        n = pollProperties.n();
        t = pollProperties.t();
        activeSources = newSources;
        pollingScheduler.start(pollTasks, n, t);
    }

    public void stop() {
        if (!running.get()) return;
        pollingScheduler.stop();
        activeSources = Map.of();
        running.set(false);
    }

    public StatusDto status() {
        return new StatusDto(
                running.get(),
                activeSources.keySet().stream().map(DataSource::name).toList(),
                n != null ? n : basePollProperties.n(),
                t != null ? t : basePollProperties.t()
        );
    }
}
