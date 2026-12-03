package dev.goltsov.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.exception.InvalidRequestException;
import dev.goltsov.exception.PollingAlreadyRunningException;
import dev.goltsov.http.PollingScheduler;
import dev.goltsov.properties.*;
import dev.goltsov.storage.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PollingServiceTest {
    @Mock
    PollingScheduler scheduler;
    @Mock
    StorgeFactory factory;
    @Mock
    Storage storage;
    @Mock
    DataSource<?> weather;

    PollingService service;

    @BeforeEach
    void setup() {
        Map<String, DataSource<?>> sources = Map.of("weather", weather);
        PollProperties defaults = new PollProperties(2, 5, FileType.JSON, "data", WriteType.APPEND, Map.of("weather", List.of(Map.of("city", "Berlin"), Map.of("city", "Paris"))));
        service = new PollingService(scheduler, sources, defaults, factory, new ObjectMapper());
    }

    @Test
    void startsWithDefaultsAndReportsStatus() {
        when(weather.name()).thenReturn("weather");
        service.start(null);
        assertTrue(service.status().running());
        assertEquals(List.of("weather"), service.status().activeSources());
        assertEquals(2, service.status().n());
        verify(scheduler).start(argThat(tasks -> tasks.size() == 2), eq(2), eq(5));
    }

    @Test
    void rejectsInvalidLimitsAndUnknownSources() {
        assertThrows(InvalidRequestException.class, () -> service.start(new PollProperties(0, 5, null, null, null, null)));
        assertThrows(InvalidRequestException.class, () -> service.start(new PollProperties(1, 0, null, null, null, null)));
        assertThrows(InvalidRequestException.class, () -> service.start(new PollProperties(1, 1, null, null, null, Map.of("missing", List.of(Map.of("x", "y"))))));
    }

    @Test
    void rejectsEmptyParameterSetsAndDuplicateStart() {
        assertThrows(InvalidRequestException.class, () -> service.start(new PollProperties(1, 1, null, null, null, Map.of("weather", List.of()))));
        service.start(null);
        assertThrows(PollingAlreadyRunningException.class, () -> service.start(null));
    }

    @Test
    void stopsAndCanStopRepeatedly() {
        service.stop();
        service.start(null);
        service.stop();
        assertFalse(service.status().running());
        assertTrue(service.status().activeSources().isEmpty());
        verify(scheduler).stop();
        assertDoesNotThrow(service::stop);
    }

    @Test
    void newWriteModeClearsStorageBeforeScheduling() {
        when(factory.create(any(), any(Path.class), any())).thenReturn(storage);
        var properties = new PollProperties(1, 1, FileType.JSON, "new-data", WriteType.NEW, Map.of("weather", List.of(Map.of("city", "Rome"))));
        service.start(properties);
        verify(storage).save(List.of(), WriteType.NEW);
    }
}
