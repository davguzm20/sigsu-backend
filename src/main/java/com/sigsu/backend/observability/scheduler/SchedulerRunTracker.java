package com.sigsu.backend.observability.scheduler;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Estado observable de las tareas programadas. No contiene lógica de negocio: solo
 * registra cuándo corrió la tarea, cuánto tardó y cuántos fallos consecutivos acumula.
 */
@Component
public class SchedulerRunTracker {

    private final long startedAtEpochSeconds = Instant.now().getEpochSecond();
    private final AtomicLong lastRunEpochSeconds = new AtomicLong(startedAtEpochSeconds);
    private final AtomicLong lastSuccessEpochSeconds = new AtomicLong(0);
    private final AtomicLong lastDurationMs = new AtomicLong(0);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicBoolean hasRun = new AtomicBoolean(false);
    private final AtomicBoolean lastRunSucceeded = new AtomicBoolean(true);

    public void recordSuccess(long durationMs) {
        long now = Instant.now().getEpochSecond();
        lastRunEpochSeconds.set(now);
        lastSuccessEpochSeconds.set(now);
        lastDurationMs.set(durationMs);
        consecutiveFailures.set(0);
        hasRun.set(true);
        lastRunSucceeded.set(true);
    }

    public void recordFailure(long durationMs) {
        lastRunEpochSeconds.set(Instant.now().getEpochSecond());
        lastDurationMs.set(durationMs);
        consecutiveFailures.incrementAndGet();
        hasRun.set(true);
        lastRunSucceeded.set(false);
    }

    public long getStartedAtEpochSeconds() {
        return startedAtEpochSeconds;
    }

    public long getLastRunEpochSeconds() {
        return lastRunEpochSeconds.get();
    }

    public long getLastSuccessEpochSeconds() {
        return lastSuccessEpochSeconds.get();
    }

    public long getLastDurationMs() {
        return lastDurationMs.get();
    }

    public int getConsecutiveFailures() {
        return consecutiveFailures.get();
    }

    public boolean hasRun() {
        return hasRun.get();
    }

    public boolean wasLastRunSuccessful() {
        return lastRunSucceeded.get();
    }
}
