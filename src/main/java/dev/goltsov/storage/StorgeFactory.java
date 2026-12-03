package dev.goltsov.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.goltsov.properties.PollProperties;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

@Component
public class StorgeFactory {
    public Storage create(PollProperties settings, Path path, ObjectMapper mapper) {
        return switch (settings.fileType()) {
            case JSON -> new JsonStorage(mapper, path);
            case CSV -> new CsvStorage(mapper, path);
        };
    }
}
