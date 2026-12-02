package com.sigsu.backend.observability.health;

import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Expone en {@code /actuator/health} si el barrido de vencimientos sigue ejecutándose.
 * Se marca DOWN si la tarea lleva tres intervalos sin correr o si acumula tres fallos.
 */
@Component
public class NotificationSchedulerHealthIndicator implements HealthIndicator {

    private static final int MAX_CONSECUTIVE_FAILURES = 3;

    private final SchedulerRunTracker tracker;
    private final long staleAfterMs;

    public NotificationSchedulerHealthIndicator(SchedulerRunTracker tracker,
                                                @Value("${sigsu.notificaciones.intervalo-ms:300000}") long intervalMs) {
        this.tracker = tracker;
        this.staleAfterMs = Math.max(intervalMs * 3, 60_000);
    }

    @Override
    public Health health() {
        long ageMs = Math.max(0, Duration.between(
                Instant.ofEpochSecond(tracker.getLastRunEpochSeconds()), Instant.now()).toMillis());

        Health.Builder builder = Health.up()
                .withDetail("hasRun", tracker.hasRun())
                .withDetail("lastRun", Instant.ofEpochSecond(tracker.getLastRunEpochSeconds()).toString())
                .withDetail("lastSuccess", tracker.getLastSuccessEpochSeconds() == 0
                        ? "never"
                        : Instant.ofEpochSecond(tracker.getLastSuccessEpochSeconds()).toString())
                .withDetail("lastDurationMs", tracker.getLastDurationMs())
                .withDetail("consecutiveFailures", tracker.getConsecutiveFailures())
                .withDetail("ageSeconds", ageMs / 1000)
                .withDetail("staleAfterSeconds", staleAfterMs / 1000);

        if (tracker.getConsecutiveFailures() >= MAX_CONSECUTIVE_FAILURES) {
            return builder.down()
                    .withDetail("reason", "La tarea de vencimientos acumula fallos consecutivos")
                    .build();
        }
        if (ageMs > staleAfterMs) {
            return builder.down()
                    .withDetail("reason", "La tarea de vencimientos no se ejecuta dentro del intervalo esperado")
                    .build();
        }
        return builder.build();
    }
}
