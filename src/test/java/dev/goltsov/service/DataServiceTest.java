package dev.goltsov.service;

import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.exception.InvalidRequestException;
import dev.goltsov.storage.Storage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DataServiceTest {

    @Mock
    PollingService pollingService;
    @Mock
    Storage storage;
    @Mock
    DataSource<?> dataSource;

    @Test
    void returnsAllOrFiltersBySource() {
        var records = List.of(
                new AggregatedRecord("weather", "", Instant.EPOCH, Map.of()),
                new AggregatedRecord("crypto", "", Instant.EPOCH, Map.of()));
        when(pollingService.getStorage()).thenReturn(storage);
        when(storage.readAll()).thenReturn(records);
        var service = new DataService(pollingService, Map.of("weather", dataSource, "crypto", dataSource));
        assertEquals(2, service.read(null).size());
        assertEquals("weather", service.read("weather").get(0).source());
    }

    @Test
    void rejectsUnknownSource() {
        var service = new DataService(pollingService, Map.of("weather", dataSource));
        assertThrows(InvalidRequestException.class, () -> service.read("unknown"));
        verifyNoInteractions(pollingService);
    }
}
