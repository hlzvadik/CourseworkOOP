package dev.goltsov.controller;

import dev.goltsov.entities.agregate.AggregatedRecord;
import dev.goltsov.entities.agregate.DataSource;
import dev.goltsov.entities.dto.StatusDto;
import dev.goltsov.exception.InvalidRequestException;
import dev.goltsov.exception.PollingAlreadyRunningException;
import dev.goltsov.exceptionhandler.GlobalExceptionHandler;
import dev.goltsov.properties.PollProperties;
import dev.goltsov.service.DataService;
import dev.goltsov.service.PollingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.*;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ControllerTest {
    PollingService polling;
    DataService data;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        polling = mock(PollingService.class);
        data = mock(DataService.class);
        mvc = MockMvcBuilders.standaloneSetup(new PollingController(polling), new DataController(data))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void pollingStatusEndpoint() throws Exception {
        when(polling.status()).thenReturn(new StatusDto(true, List.of("weather"), 3, 10));
        mvc.perform(get("/polling/status")).andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true))
                .andExpect(jsonPath("$.activeSources[0]").value("weather"))
                .andExpect(jsonPath("$.n").value(3));
    }

    @Test
    void startAndStopEndpoints() throws Exception {
        DataSource<?> mockSource = mock(DataSource.class);
        Map<DataSource<?>, List<Map<String, String>>> sources = Map.of(
                mockSource,
                List.of(Map.of("city", "Berlin"))
        );
        when(polling.getActiveSources()).thenReturn(sources);
        mvc.perform(post("/polling/start").contentType("application/json").content("{}"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Start for sources")));
        mvc.perform(post("/polling/stop"))
                .andExpect(status().isOk())
                .andExpect(content().string("Stop"));
        verify(polling).start(any(PollProperties.class));
        verify(polling).stop();
    }

    @Test
    void dataEndpointSupportsOptionalSource() throws Exception {
        var record = new AggregatedRecord("weather", "city=Berlin", Instant.EPOCH, Map.of("temperature", "10"));
        when(data.read("weather")).thenReturn(List.of(record));
        mvc.perform(get("/data").param("source", "weather"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].source").value("weather"));
        verify(data).read("weather");
    }

    @Test
    void mapsInvalidRequestTo400() throws Exception {
        when(data.read("bad")).thenThrow(new InvalidRequestException("Unknown source"));
        mvc.perform(get("/data").param("source", "bad"))
                .andExpect(status().isBadRequest()).andExpect(content().string("Unknown source"));
    }

    @Test
    void mapsDuplicateStartTo409() throws Exception {
        doThrow(new PollingAlreadyRunningException("Already started")).when(polling).start(any());
        mvc.perform(post("/polling/start").contentType("application/json").content("{}"))
                .andExpect(status().isConflict()).andExpect(content().string("Already started"));
    }
}
