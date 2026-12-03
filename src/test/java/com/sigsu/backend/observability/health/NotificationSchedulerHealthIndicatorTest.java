package com.sigsu.backend.observability.health;

import com.sigsu.backend.observability.scheduler.SchedulerRunTracker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Health;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationSchedulerHealthIndicatorTest {

    @Test
    @DisplayName("UT-OBS-15 reporta UP cuando la tarea se ejecutó recientemente")
    void reportsUp() {
        SchedulerRunTracker tracker = new SchedulerRunTracker();
        tracker.recordSuccess(20);
        NotificationSchedulerHealthIndicator indicator = new NotificationSchedulerHealthIndicator(tracker, 60_000);

        Health health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("UP");
        assertThat(health.getDetails()).containsEntry("consecutiveFailures", 0)
                .containsEntry("hasRun", true);
    }

    @Test
    @DisplayName("UT-OBS-16 reporta DOWN cuando la tarea se queda atascada")
    void reportsStaleScheduler() {
        SchedulerRunTracker tracker = new SchedulerRunTracker();
        AtomicLong lastRun = (AtomicLong) ReflectionTestUtils.getField(tracker, "lastRunEpochSeconds");
        lastRun.set(Instant.now().minusSeconds(120).getEpochSecond());
        NotificationSchedulerHealthIndicator indicator = new NotificationSchedulerHealthIndicator(tracker, 1_000);

        Health health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
        assertThat(health.getDetails().get("reason").toString()).contains("no se ejecuta");
    }

    @Test
    @DisplayName("UT-OBS-17 reporta DOWN después de tres fallos consecutivos")
    void reportsConsecutiveFailures() {
        SchedulerRunTracker tracker = new SchedulerRunTracker();
        tracker.recordFailure(10);
        tracker.recordFailure(10);
        tracker.recordFailure(10);
        NotificationSchedulerHealthIndicator indicator = new NotificationSchedulerHealthIndicator(tracker, 60_000);

        Health health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DOWN");
        assertThat(health.getDetails()).containsEntry("consecutiveFailures", 3);
    }
}
