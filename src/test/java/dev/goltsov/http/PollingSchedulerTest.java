package dev.goltsov.http;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PollingSchedulerTest {
    @Test
    void limitsParallelTasksAndStopsScheduledWork() throws Exception {
        var executor = new ScheduledThreadPoolExecutor(1);
        var scheduler = new PollingScheduler(executor);
        var active = new AtomicInteger();
        var maximum = new AtomicInteger();
        var entered = new CountDownLatch(2);
        var release = new CountDownLatch(1);
        Runnable task = () -> {
            int now = active.incrementAndGet();
            maximum.accumulateAndGet(now, Math::max);
            entered.countDown();
            try {
                if (!release.await(2, TimeUnit.SECONDS)) {
                    throw new RuntimeException("Broke");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                active.decrementAndGet();
            }
        };
        scheduler.start(List.of(task, task, task), 2, 30);
        assertTrue(entered.await(2, TimeUnit.SECONDS));
        assertEquals(2, maximum.get());
        release.countDown();
        scheduler.stop();
        scheduler.shutdown();
        assertTrue(executor.isShutdown());
    }

    @Test
    void stopBeforeStartIsSafe() {
        var executor = new ScheduledThreadPoolExecutor(1);
        var scheduler = new PollingScheduler(executor);
        assertDoesNotThrow(scheduler::stop);
        scheduler.shutdown();
    }
}
