package dev.goltsov.controller;

import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.service.DataService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/data")
public class DataController {

    private final DataService dataService;

    public DataController(DataService dataService) {
        this.dataService = dataService;
    }

    @GetMapping
    public List<AggregatedRecord> data(@RequestParam(required = false) String source) {
        return dataService.read(source);
    }

}
