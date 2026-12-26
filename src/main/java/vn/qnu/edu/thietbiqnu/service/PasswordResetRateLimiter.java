package vn.qnu.edu.thietbiqnu.service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Giới hạn tần suất yêu cầu quên mật khẩu: tối đa 3 lần / 15 phút cho mỗi mã tài khoản.
 */
@Service
public class PasswordResetRateLimiter {

    private static final int MAX_REQUESTS = 3;
    private static final int WINDOW_MINUTES = 15;

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public boolean allow(String userCode) {
        if (userCode == null) return false;
        String key = userCode.trim().toLowerCase();
        Window w = windows.computeIfAbsent(key, k -> new Window());
        synchronized (w) {
            LocalDateTime now = LocalDateTime.now();
            if (w.windowStart == null || w.windowStart.plusMinutes(WINDOW_MINUTES).isBefore(now)) {
                w.windowStart = now;
                w.count = 0;
            }
            if (w.count >= MAX_REQUESTS) {
                return false;
            }
            w.count += 1;
            return true;
        }
    }

    private static class Window {
        LocalDateTime windowStart;
        int count;
    }
}
