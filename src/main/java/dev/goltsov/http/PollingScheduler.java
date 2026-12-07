package dev.goltsov.http;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class PollingScheduler {
    private final ScheduledThreadPoolExecutor scheduledThreadPoolExecutor;
    private final List<Future<?>> futures = new ArrayList<>();

    public PollingScheduler(ScheduledThreadPoolExecutor scheduledThreadPoolExecutor) {
        this.scheduledThreadPoolExecutor = scheduledThreadPoolExecutor;
    }

    public synchronized void start(List<? extends Runnable> tasks, int n, int t) {
        scheduledThreadPoolExecutor.setCorePoolSize(n);
        for (Runnable task: tasks) {
            if (t != 0) {
                futures.add(scheduledThreadPoolExecutor.scheduleWithFixedDelay(task, 0, t, TimeUnit.SECONDS));
            } else {
                futures.add(scheduledThreadPoolExecutor.scheduleWithFixedDelay(task, 0, 1, TimeUnit.MILLISECONDS));
            }
        }
    }

    public synchronized void stop() {
        futures.forEach(f -> f.cancel(false));
        futures.clear();
    }

    @PreDestroy
    public void shutdown() {
        scheduledThreadPoolExecutor.shutdown();
        try {
            if (!scheduledThreadPoolExecutor.awaitTermination(15, TimeUnit.SECONDS)) {
                log.warn("Tasks did not finish in time, forcing shutdown");
                scheduledThreadPoolExecutor.shutdownNow();
                if (!scheduledThreadPoolExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                    log.error("Shutdown did not work");
                }
            }
        } catch (InterruptedException e) {
            scheduledThreadPoolExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
