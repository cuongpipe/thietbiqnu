package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTests {

    @Test
    void randomUsernamesCannotGrowAttemptStorageBeyondLimit() {
        LoginAttemptService service = new LoginAttemptService(Clock.systemUTC());

        for (int i = 0; i < LoginAttemptService.MAX_TRACKED_ACCOUNTS + 500; i++) {
            service.recordFailure("random-user-" + i);
        }

        assertThat(service.trackedAccountCount()).isEqualTo(LoginAttemptService.MAX_TRACKED_ACCOUNTS);
    }

    @Test
    void activeLockSurvivesStoragePressureFromNewUsernamesUntilItExpires() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(clock);
        for (int i = 0; i < LoginAttemptService.MAX_FAILED_ATTEMPTS; i++) {
            service.recordFailure("protected-account");
        }

        for (int i = 0; i < LoginAttemptService.MAX_TRACKED_ACCOUNTS + 500; i++) {
            service.recordFailure("pressure-user-" + i);
        }

        assertThat(service.trackedAccountCount()).isEqualTo(LoginAttemptService.MAX_TRACKED_ACCOUNTS);
        clock.advance(Duration.ofMinutes(14).plusSeconds(59));
        assertThat(service.isLocked("protected-account")).isTrue();
        clock.advance(Duration.ofSeconds(1));
        assertThat(service.isLocked("protected-account")).isFalse();
    }

    @Test
    void fullStoreOfActiveLocksDoesNotEvictALockOrAddANewAccount() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(clock);
        for (int account = 0; account < LoginAttemptService.MAX_TRACKED_ACCOUNTS; account++) {
            String userCode = "locked-user-" + account;
            for (int failure = 0; failure < LoginAttemptService.MAX_FAILED_ATTEMPTS; failure++) {
                service.recordFailure(userCode);
            }
        }

        assertThat(service.trackedAccountCount()).isEqualTo(LoginAttemptService.MAX_TRACKED_ACCOUNTS);
        assertThat(service.isCapacitySaturated()).isTrue();
        assertThat(service.recordFailure("new-user-at-capacity")).isFalse();
        assertThat(service.isLocked("new-user-at-capacity")).isTrue();
        assertThat(service.isLocked("locked-user-0")).isTrue();
        assertThat(service.isLocked("locked-user-9999")).isTrue();
        assertThat(service.failedCount("new-user-at-capacity")).isZero();
        assertThat(service.trackedAccountCount()).isEqualTo(LoginAttemptService.MAX_TRACKED_ACCOUNTS);

        clock.advance(Duration.ofMinutes(15));
        assertThat(service.isCapacitySaturated()).isFalse();
        assertThat(service.isLocked("new-user-at-capacity")).isFalse();
    }

    @Test
    void successfulLoginClearsFailureCountAndLock() {
        LoginAttemptService service = new LoginAttemptService(Clock.systemUTC());
        for (int i = 0; i < LoginAttemptService.MAX_FAILED_ATTEMPTS; i++) {
            service.recordFailure("successful-user");
        }
        assertThat(service.isLocked("successful-user")).isTrue();

        service.recordSuccess("successful-user");

        assertThat(service.isLocked("successful-user")).isFalse();
        assertThat(service.failedCount("successful-user")).isZero();
        service.recordFailure("successful-user");
        assertThat(service.failedCount("successful-user")).isEqualTo(1);
    }

    @Test
    void attemptsExpireAfterInactivityTtl() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        LoginAttemptService service = new LoginAttemptService(clock);
        service.recordFailure("inactive-user");

        clock.advance(Duration.ofMinutes(31));

        assertThat(service.failedCount("inactive-user")).isZero();
        assertThat(service.trackedAccountCount()).isZero();
    }

    @Test
    void concurrentFailuresAreCountedWithoutLostUpdates() throws Exception {
        LoginAttemptService service = new LoginAttemptService(Clock.systemUTC());
        int attempts = 64;
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch ready = new CountDownLatch(16);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < attempts; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    service.recordFailure("concurrent-user");
                    return null;
                }));
            }
            assertThat(ready.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<?> future : futures) {
                future.get();
            }
        } finally {
            executor.shutdownNow();
        }

        assertThat(service.failedCount("concurrent-user")).isEqualTo(attempts);
        assertThat(service.isLocked("concurrent-user")).isTrue();
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            current = initial;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }

        private void advance(Duration duration) {
            current = current.plus(duration);
        }
    }
}
