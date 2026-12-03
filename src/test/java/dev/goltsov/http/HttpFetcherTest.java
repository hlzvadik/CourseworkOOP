package dev.goltsov.http;

import dev.goltsov.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HttpFetcherTest {
    
    @Mock
    HttpApiClient httpApiClient;
    @Mock
    HttpResponse<String> response;
    
    @Test
    void returnsBodyForSuccessfulResponse() throws Exception {
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"ok\":true}");
        when(httpApiClient.doRequest(any(HttpRequest.class))).thenReturn(response);
        assertEquals("{\"ok\":true}", new HttpFetcher(httpApiClient).get("https://example.com/data"));
    }

    @Test
    void rejectsNon200Response() throws Exception {
        when(response.statusCode()).thenReturn(503);
        when(httpApiClient.doRequest(any(HttpRequest.class))).thenReturn(response);
        assertThrows(ApiException.class, () -> new HttpFetcher(httpApiClient).get("https://example.com/data"));
    }

    @Test
    void translatesInvalidUrlTimeoutAndIoFailure() throws Exception {
        var fetcher = new HttpFetcher(httpApiClient);
        assertThrows(ApiException.class, () -> fetcher.get("not a url"));
        when(httpApiClient.doRequest(any(HttpRequest.class))).thenThrow(new HttpTimeoutException("timeout"));
        assertThrows(ApiException.class, () -> fetcher.get("https://example.com/slow"));
        when(httpApiClient.doRequest(any(HttpRequest.class))).thenThrow(new IOException("offline"));
        assertThrows(ApiException.class, () -> fetcher.get("https://example.com/offline"));
    }
}
