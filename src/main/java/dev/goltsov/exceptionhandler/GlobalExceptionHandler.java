package dev.goltsov.exceptionhandler;

import dev.goltsov.exception.InvalidRequestException;
import dev.goltsov.exception.PollingAlreadyRunningException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<String> handleInvalidRequestException(InvalidRequestException e) {
        return ResponseEntity.status(400).body(e.getMessage());
    }

    @ExceptionHandler(PollingAlreadyRunningException.class)
    public ResponseEntity<String> handleIllegalState(PollingAlreadyRunningException e) {
        return ResponseEntity.status(409).body(e.getMessage());
    }

}
