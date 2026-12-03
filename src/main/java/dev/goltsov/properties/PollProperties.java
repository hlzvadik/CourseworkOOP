package dev.goltsov.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "poll")
public record PollProperties(
        Integer n,
        Integer t,
        FileType fileType,
        String outputFileName,
        WriteType writeType,
        Map<String, List<Map<String, String>>> apiVariables
) {
    public Path getPath() {
        return Path.of(outputFileName + "." + fileType.name().toLowerCase());
    }
}
