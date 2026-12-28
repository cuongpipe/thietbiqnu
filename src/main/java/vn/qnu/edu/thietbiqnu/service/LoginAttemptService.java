package vn.qnu.edu.thietbiqnu.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Dịch vụ theo dõi số lần đăng nhập sai liên tiếp theo mã tài khoản trong bộ nhớ RAM.
 * Đạt 5 lần sai liên tiếp → khóa tạm 15 phút (thông báo tiếng Việt), riêng biệt với trạng thái khóa hành chính IsAdminLocked (UC15, BR-05).
 */
@Service
public class LoginAttemptService {

    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final int LOCK_DURATION_MINUTES = 15;

    static final int MAX_TRACKED_ACCOUNTS = 10_000;
    private static final Duration ENTRY_TTL = Duration.ofMinutes(30);
    private static final int CLEANUP_INTERVAL_OPERATIONS = 64;

    private final Clock clock;
    private final Map<String, AttemptInfo> attempts = new LinkedHashMap<>(16, 0.75f, true);
    private long operationsSinceCleanup;

    public LoginAttemptService() {
        this(Clock.systemDefaultZone());
    }

    LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    private record AttemptInfo(int failedCount, LocalDateTime lockedUntil, LocalDateTime lastAttemptAt) {
    }

    /**
     * Ghi nhận lần đăng nhập sai cho mã tài khoản. Trả về true nếu tài khoản bị khóa do đạt ngưỡng.
     */
    public synchronized boolean recordFailure(String userCode) {
        LocalDateTime now = LocalDateTime.now(clock);
        cleanupExpiredPeriodically(now);
        String code = normalize(userCode);
        AttemptInfo current = getCurrentAttempt(code, now);

        int newCount;
        LocalDateTime lockedUntil;
        if (current != null && isActivelyLocked(current, now)) {
            // Đang trong khung khóa, vẫn cộng số lần sai nhưng không gia hạn khóa
            newCount = current.failedCount() + 1;
            lockedUntil = current.lockedUntil();
        } else {
            // Nếu khóa trước đó đã hết hạn (lockedUntil trong quá khứ), reset bộ đếm về 0
            int baseCount = 0;
            if (current != null && current.lockedUntil() != null && !now.isBefore(current.lockedUntil())) {
                baseCount = 0;
            } else {
                baseCount = current == null ? 0 : current.failedCount();
            }
            newCount = baseCount + 1;
            lockedUntil = newCount >= MAX_FAILED_ATTEMPTS ? now.plusMinutes(LOCK_DURATION_MINUTES) : null;
        }

        if (current == null && attempts.size() >= MAX_TRACKED_ACCOUNTS) {
            removeExpired(now);
            if (attempts.size() >= MAX_TRACKED_ACCOUNTS) {
                if (!evictOldestUnlockedAttempt(now)) {
                    log.warn("Login-attempt storage is full of active locks; cannot track another account.");
                    return false;
                }
            }
        }
        attempts.put(code, new AttemptInfo(newCount, lockedUntil, now));
        return newCount >= MAX_FAILED_ATTEMPTS;
    }

    /**
     * Ghi nhận đăng nhập thành công: xóa bộ đếm sai và khóa (nếu có).
     */
    public synchronized void recordSuccess(String userCode) {
        cleanupExpiredPeriodically(LocalDateTime.now(clock));
        attempts.remove(normalize(userCode));
    }

    /**
     * Kiểm tra tài khoản hiện đang bị khóa do quá số lần sai mật khẩu hay không.
     */
    public synchronized boolean isLocked(String userCode) {
        LocalDateTime now = LocalDateTime.now(clock);
        AttemptInfo current = getCurrentAttempt(normalize(userCode), now);
        return (current != null && isActivelyLocked(current, now)) || isStorageSaturated(now);
    }

    public synchronized boolean isCapacitySaturated() {
        return isStorageSaturated(LocalDateTime.now(clock));
    }

    /**
     * Lấy số lần đăng nhập sai hiện tại của tài khoản.
     */
    public synchronized int failedCount(String userCode) {
        AttemptInfo current = getCurrentAttempt(normalize(userCode), LocalDateTime.now(clock));
        return current == null ? 0 : current.failedCount();
    }

    synchronized int trackedAccountCount() {
        LocalDateTime now = LocalDateTime.now(clock);
        removeExpired(now);
        return attempts.size();
    }

    @Scheduled(fixedDelay = 60_000)
    synchronized void cleanupExpiredAttempts() {
        removeExpired(LocalDateTime.now(clock));
        operationsSinceCleanup = 0;
    }

    private AttemptInfo getCurrentAttempt(String code, LocalDateTime now) {
        AttemptInfo current = attempts.get(code);
        if (current != null && isExpired(current, now)) {
            attempts.remove(code);
            return null;
        }
        // Nếu khóa trước đó đã hết hạn (lockedUntil trong quá khứ), reset bộ đếm về 0
        if (current != null && current.lockedUntil() != null && !now.isBefore(current.lockedUntil())) {
            AttemptInfo reset = new AttemptInfo(0, null, current.lastAttemptAt());
            attempts.put(code, reset);
            return reset;
        }
        return current;
    }

    private void cleanupExpiredPeriodically(LocalDateTime now) {
        operationsSinceCleanup++;
        if (operationsSinceCleanup >= CLEANUP_INTERVAL_OPERATIONS) {
            removeExpired(now);
            operationsSinceCleanup = 0;
        }
    }

    private void removeExpired(LocalDateTime now) {
        attempts.entrySet().removeIf(entry -> isExpired(entry.getValue(), now));
    }

    private boolean evictOldestUnlockedAttempt(LocalDateTime now) {
        Iterator<Map.Entry<String, AttemptInfo>> iterator = attempts.entrySet().iterator();
        while (iterator.hasNext()) {
            if (!isActivelyLocked(iterator.next().getValue(), now)) {
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    private boolean isStorageSaturated(LocalDateTime now) {
        if (attempts.size() < MAX_TRACKED_ACCOUNTS) {
            return false;
        }
        for (AttemptInfo attempt : attempts.values()) {
            if (!isActivelyLocked(attempt, now)) {
                return false;
            }
        }
        return true;
    }

    private boolean isActivelyLocked(AttemptInfo attempt, LocalDateTime now) {
        return attempt.lockedUntil() != null && now.isBefore(attempt.lockedUntil());
    }

    private boolean isExpired(AttemptInfo attempt, LocalDateTime now) {
        return !now.isBefore(attempt.lastAttemptAt().plus(ENTRY_TTL));
    }

    private String normalize(String userCode) {
        return (userCode == null ? "" : userCode.trim()).toLowerCase(Locale.ROOT);
    }
}
