package dev.goltsov.exception;

public class PollingAlreadyRunningException extends IllegalStateException {
    public PollingAlreadyRunningException(String message) {
        super(message);
    }
}
