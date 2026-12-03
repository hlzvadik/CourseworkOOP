package dev.goltsov.http;

import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.storage.Storage;
import dev.goltsov.properties.WriteType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.*;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PollTaskTest {

    @Mock
    DataSource<?> source = mock(DataSource.class);
    @Mock
    Storage storage = mock(Storage.class);

    @Test
    void fetchesAndAppendsRecords() {
        var records = List.of(new AggregatedRecord("test", "x=1", Instant.EPOCH, Map.of()));
        when(source.name()).thenReturn("test");
        when(source.fetch(Map.of("x", "1"))).thenReturn(records);
        new PollTask(source, Map.of("x", "1"), storage).run();
        verify(storage).save(records, WriteType.APPEND);
    }

    @Test
    void fetchFailureDoesNotEscapeTask() {
        when(source.name()).thenReturn("test");
        when(source.fetch(anyMap())).thenThrow(new IllegalStateException("failed"));
        new PollTask(source, Map.of(), mock(Storage.class)).run();
    }
}
