package dev.goltsov.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.exception.StorageException;
import dev.goltsov.properties.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class StorageTest {
    @TempDir
    Path temp;
    ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    AggregatedRecord record(String title) {
        return new AggregatedRecord("hackernews", "query=java", Instant.parse("2026-01-01T00:00:00Z"), Map.of("title", title));
    }

    @Test
    void jsonNewAppendAndRead() {
        var storage = new JsonStorage(mapper, temp.resolve("data.json"));
        storage.save(List.of(record("one")), WriteType.NEW);
        storage.save(List.of(record("two")), WriteType.APPEND);
        assertEquals(List.of("one", "two"), storage.readAll().stream().map(r -> r.values().get("title")).toList());
    }

    @Test
    void csvNewAppendAndRead() {
        var storage = new CsvStorage(mapper, temp.resolve("nested/data.csv"));
        storage.save(List.of(record("first, with comma")), WriteType.NEW);
        storage.save(List.of(record("second")), WriteType.APPEND);
        var result = storage.readAll();
        assertEquals(2, result.size());
        assertEquals("first, with comma", result.get(0).values().get("title"));
        assertEquals("second", result.get(1).values().get("title"));
    }

    @Test
    void emptyAndMissingFilesReturnEmptyLists() {
        assertTrue(new JsonStorage(mapper, temp.resolve("missing.json")).readAll().isEmpty());
        assertTrue(new CsvStorage(mapper, temp.resolve("missing.csv")).readAll().isEmpty());
    }

    @Test
    void invalidJsonIsReportedAsStorageException() throws Exception {
        Path file = temp.resolve("broken.json");
        Files.writeString(file, "not-json");
        assertThrows(StorageException.class, () -> new JsonStorage(mapper, file).readAll());
    }

    @Test
    void factorySelectsCorrectStorage() {
        var factory = new StorgeFactory();
        var json = new PollProperties(1, 1, FileType.JSON, "out", WriteType.NEW, Map.of());
        var csv = new PollProperties(1, 1, FileType.CSV, "out", WriteType.NEW, Map.of());
        assertInstanceOf(JsonStorage.class, factory.create(json, temp.resolve("a.json"), mapper));
        assertInstanceOf(CsvStorage.class, factory.create(csv, temp.resolve("a.csv"), mapper));
    }
}
