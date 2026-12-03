package dev.goltsov.entities.dto;

import java.util.List;

public record StatusDto(
        Boolean running,
        List<String> activeSources,
        Integer n,
        Integer t
) {
}
