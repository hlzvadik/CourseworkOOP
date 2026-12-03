package dev.goltsov.controller;

import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.properties.PollProperties;
import dev.goltsov.service.PollingService;
import dev.goltsov.entities.dto.StatusDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.stream.Collectors;

@RestController
@RequestMapping("/polling")
public class PollingController {

    private final PollingService pollingService;

    public PollingController(PollingService pollingService) {
        this.pollingService = pollingService;
    }

    @PostMapping("/start")
    public ResponseEntity<String> pollingStart(@RequestBody(required = false) PollProperties pollProperties) {
        pollingService.start(pollProperties);
        return ResponseEntity.ok("Start for sources: " + pollingService.getActiveSources().keySet().stream().map(DataSource::name).toList());
    }

    @PostMapping("/stop")
    public ResponseEntity<String> pollingStop() {
        pollingService.stop();
        return ResponseEntity.ok("Stop");
    }

    @GetMapping("/status")
    public ResponseEntity<StatusDto> pollingStatus() {
        return ResponseEntity.ok(pollingService.status());
    }
}
