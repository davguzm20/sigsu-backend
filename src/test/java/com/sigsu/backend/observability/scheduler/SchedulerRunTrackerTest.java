package com.sigsu.backend.observability.scheduler;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchedulerRunTrackerTest {

    @Test
    @DisplayName("UT-OBS-13 registra una ejecución exitosa y reinicia los fallos")
    void recordsSuccess() {
        SchedulerRunTracker tracker = new SchedulerRunTracker();

        tracker.recordFailure(1000);
        tracker.recordFailure(1000);
        tracker.recordSuccess(125);

        assertThat(tracker.hasRun()).isTrue();
        assertThat(tracker.wasLastRunSuccessful()).isTrue();
        assertThat(tracker.getConsecutiveFailures()).isZero();
        assertThat(tracker.getLastDurationMs()).isEqualTo(125);
        assertThat(tracker.getLastRunEpochSeconds()).isPositive();
        assertThat(tracker.getLastSuccessEpochSeconds()).isEqualTo(tracker.getLastRunEpochSeconds());
    }

    @Test
    @DisplayName("UT-OBS-14 acumula fallos sin perder la última ejecución exitosa")
    void recordsFailures() {
        SchedulerRunTracker tracker = new SchedulerRunTracker();
        tracker.recordSuccess(50);
        long lastSuccess = tracker.getLastSuccessEpochSeconds();

        tracker.recordFailure(200);
        tracker.recordFailure(300);

        assertThat(tracker.getConsecutiveFailures()).isEqualTo(2);
        assertThat(tracker.wasLastRunSuccessful()).isFalse();
        assertThat(tracker.getLastSuccessEpochSeconds()).isEqualTo(lastSuccess);
        assertThat(tracker.getLastDurationMs()).isEqualTo(300);
    }
}
