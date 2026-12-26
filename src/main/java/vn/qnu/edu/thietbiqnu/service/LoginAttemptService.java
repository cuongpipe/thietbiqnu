package vn.qnu.edu.thietbiqnu.service;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import org.springframework.stereotype.Service;

/**
 * Dịch vụ theo dõi số lần đăng nhập sai liên tiếp theo mã tài khoản trong bộ nhớ RAM.
 * Đạt 5 lần sai liên tiếp → khóa tạm 15 phút (thông báo tiếng Việt), riêng biệt với trạng thái khóa hành chính IsAdminLocked (UC15, BR-05).
 */
@Service
public class LoginAttemptService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    public static final int LOCK_DURATION_MINUTES = 15;

    private final ConcurrentHashMap<String, AttemptInfo> attempts = new ConcurrentHashMap<>();

    private record AttemptInfo(int failedCount, LocalDateTime lockedUntil) {
    }

    /**
     * Ghi nhận lần đăng nhập sai cho mã tài khoản. Trả về true nếu tài khoản bị khóa do đạt ngưỡng.
     */
    public boolean recordFailure(String userCode) {
        String code = (userCode == null ? "" : userCode.trim()).toLowerCase();
        AttemptInfo current = attempts.get(code);
        LocalDateTime now = LocalDateTime.now();

        int newCount;
        LocalDateTime lockedUntil;
        if (current != null && current.lockedUntil() != null && now.isBefore(current.lockedUntil())) {
            // Đang trong khung khóa, vẫn cộng số lần sai nhưng không gia hạn khóa
            newCount = current.failedCount() + 1;
            lockedUntil = current.lockedUntil();
        } else {
            newCount = (current == null ? 0 : current.failedCount()) + 1;
            lockedUntil = newCount >= MAX_FAILED_ATTEMPTS ? now.plusMinutes(LOCK_DURATION_MINUTES) : null;
        }

        attempts.put(code, new AttemptInfo(newCount, lockedUntil));
        return newCount >= MAX_FAILED_ATTEMPTS;
    }

    /**
     * Ghi nhận đăng nhập thành công: xóa bộ đếm sai và khóa (nếu có).
     */
    public void recordSuccess(String userCode) {
        String code = (userCode == null ? "" : userCode.trim()).toLowerCase();
        attempts.remove(code);
    }

    /**
     * Kiểm tra tài khoản hiện đang bị khóa do quá số lần sai mật khẩu hay không.
     */
    public boolean isLocked(String userCode) {
        String code = (userCode == null ? "" : userCode.trim()).toLowerCase();
        AttemptInfo current = attempts.get(code);
        return current != null
                && current.lockedUntil() != null
                && LocalDateTime.now().isBefore(current.lockedUntil());
    }

    /**
     * Lấy thời gian còn lại (phút) của khung khóa, hoặc 0 nếu chưa bị khóa.
     */
    public long remainingLockMinutes(String userCode) {
        String code = (userCode == null ? "" : userCode.trim()).toLowerCase();
        AttemptInfo current = attempts.get(code);
        if (current == null || current.lockedUntil() == null) {
            return 0;
        }
        long seconds = java.time.temporal.ChronoUnit.SECONDS.between(LocalDateTime.now(), current.lockedUntil());
        long minutes = (seconds + 59) / 60; // ceil
        return minutes > 0 ? minutes : 0;
    }

    /**
     * Lấy số lần đăng nhập sai hiện tại của tài khoản.
     */
    public int failedCount(String userCode) {
        String code = (userCode == null ? "" : userCode.trim()).toLowerCase();
        AttemptInfo current = attempts.get(code);
        return current == null ? 0 : current.failedCount();
    }
}
