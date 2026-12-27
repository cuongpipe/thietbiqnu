package vn.qnu.edu.thietbiqnu.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.SseService;

@Slf4j
@Service
public class PasswordResetService {

    private static final int TOKEN_BYTES = 32;
    private static final int EXPIRY_MINUTES = 30;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final SessionRegistry sessionRegistry;
    private final AuditLogRepository auditLogRepository;
    private final PasswordResetRateLimiter rateLimiter;
    private final SseService sseService;
    private final JavaMailSender mailSender; // may be null if not configured
    private final Clock clock;
    private final ConcurrentHashMap<String, Instant> lastSent = new ConcurrentHashMap<>();
    private static final long COOLDOWN_SECONDS = 60;

    @Value("${app.mail.from:}")
    private String mailFrom;

    @Value("${app.base.url:http://localhost:8080}")
    private String baseUrl;

    @Autowired(required = false)
    public PasswordResetService(UserRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               LoginAttemptService loginAttemptService,
                               SessionRegistry sessionRegistry,
                               AuditLogRepository auditLogRepository,
                               PasswordResetRateLimiter rateLimiter,
                               SseService sseService,
                               Clock clock,
                               JavaMailSender mailSender) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.sessionRegistry = sessionRegistry;
        this.auditLogRepository = auditLogRepository;
        this.rateLimiter = rateLimiter;
        this.sseService = sseService;
        this.clock = clock;
        this.mailSender = mailSender;
    }

    /**
     * Yêu cầu đặt lại mật khẩu. Luôn trả về cùng thông báo chung.
     * @return true nếu gửi được (hoặc giả vờ gửi), không tiết lộ tồn tại.
     */
    @Transactional
    public void requestReset(String accountOrEmail) {
        if (accountOrEmail == null || accountOrEmail.trim().isEmpty()) {
            return;
        }
        String key = accountOrEmail.trim();
        Optional<User> userOpt = userRepository.findByUserCode(key);
        if (userOpt.isEmpty()) {
            userOpt = userRepository.findByEmailIgnoreCase(key);
        }
        if (userOpt.isEmpty()) {
            return; // không tiết lộ
        }
        User user = userOpt.get();

        if (user.isAdminLocked()) {
            return; // không gửi mail cho tài khoản bị khóa hành chính
        }
        if (!rateLimiter.allow(user.getUserCode())) {
            return; // vượt giới hạn tần suất, không tiết lộ
        }

        // Cooldown 60s cho mỗi email để chống spam gửi mail
        String email = user.getEmail();
        if (email != null) {
            Instant now = Instant.now(clock);
            if (lastSent.size() > 1000) {
                lastSent.entrySet().removeIf(e -> e.getValue().plusSeconds(COOLDOWN_SECONDS).isBefore(now));
            }
            Instant last = lastSent.compute(email, (k, v) ->
                    (v != null && v.plusSeconds(COOLDOWN_SECONDS).isAfter(now)) ? v : now);
            if (last != now) {
                return; // đang trong cooldown, không gửi mail mới, vẫn trả thông báo chung
            }
        }

        // Sinh token
        byte[] bytes = new byte[TOKEN_BYTES];
        new SecureRandom().nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String hash = sha256Hex(rawToken);

        user.setResetTokenHash(hash);
        user.setResetTokenExpiry(LocalDateTime.now(clock).plusMinutes(EXPIRY_MINUTES));
        userRepository.save(user);

        // Gửi email ngoài transaction chính: bắt ngoại lệ
        sendResetEmail(user, rawToken);
    }

    private void sendResetEmail(User user, String rawToken) {
        String link = baseUrl + "/reset-password?token=" + rawToken;
        if (mailSender == null || mailFrom == null || mailFrom.trim().isEmpty()) {
            // Chưa cấu hình SMTP: ghi log cảnh báo, không làm lỗi
            log.warn("SMTP chưa cấu hình: không thể gửi email đặt lại mật khẩu cho {}", user.getUserCode());
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);
            msg.setTo(user.getEmail());
            msg.setSubject("Đặt lại mật khẩu - Hệ thống Thiết bị QNU");
            msg.setText("Xin chào " + user.getFullName() + ",\n\n"
                    + "Bạn (hoặc ai đó) đã yêu cầu đặt lại mật khẩu. Nhấn vào liên kết sau (hiệu lực 30 phút):\n"
                    + link + "\n\nNếu bạn không yêu cầu, hãy bỏ qua email này.");
            mailSender.send(msg);
        } catch (Exception e) {
            log.warn("Gửi email thất bại: {}", e.getMessage());
        }
    }

    /**
     * Kiểm tra token đặt lại mật khẩu có tồn tại và chưa hết hạn (không tiêu thụ token).
     */
    public boolean isTokenValid(String token) {
        if (token == null || token.trim().isEmpty()) return false;
        String hash = sha256Hex(token.trim());
        Optional<User> userOpt = userRepository.findByResetTokenHash(hash);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();
        return user.getResetTokenExpiry() != null
                && !user.getResetTokenExpiry().isBefore(LocalDateTime.now(clock));
    }

    /**
     * Đặt lại mật khẩu bằng token. Trả về true nếu thành công.
     */
    @Transactional
    public boolean resetPassword(String token, String newPassword) {
        if (token == null || token.trim().isEmpty()) return false;
        if (newPassword == null || newPassword.length() < 6) return false;

        String hash = sha256Hex(token.trim());
        Optional<User> userOpt = userRepository.findByResetTokenHash(hash);
        if (userOpt.isEmpty()) return false;
        User user = userOpt.get();
        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now(clock))) {
            return false; // hết hạn
        }

        // Đổi mật khẩu
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setResetTokenHash(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        // Xóa bộ đếm login attempt
        loginAttemptService.recordSuccess(user.getUserCode());

        // Hủy các phiên đang đăng nhập sau khi transaction commit (hỗ trợ OAuth2User / DefaultOidcUser)
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                expireActiveSessions(user);
                sseService.closeConnectionsForUser(user.getUserCode(), user.getEmail());
            }
        });

        // AuditLog
        auditLogRepository.save(new AuditLog(user, "DAT_LAI_MAT_KHAU",
                "Đặt lại mật khẩu thành công qua email cho tài khoản " + user.getUserCode()));
        return true;
    }

    private void expireActiveSessions(User target) {
        for (Object principal : sessionRegistry.getAllPrincipals()) {
            if (!belongsToUser(principal, target)) {
                continue;
            }
            for (SessionInformation session : sessionRegistry.getAllSessions(principal, false)) {
                session.expireNow();
            }
        }
    }

    private boolean belongsToUser(Object principal, User target) {
        if (principal instanceof UserDetails userDetails) {
            return matchesAccount(userDetails.getUsername(), target);
        }
        if (principal instanceof OAuth2User oauth2User) {
            Object userCode = oauth2User.getAttributes().get("userCode");
            Object email = oauth2User.getAttributes().get("email");
            return matchesAccount(userCode == null ? oauth2User.getName() : userCode.toString(), target)
                    || (email != null && target.getEmail().equalsIgnoreCase(email.toString()));
        }
        return principal instanceof String username && matchesAccount(username, target);
    }

    private boolean matchesAccount(String username, User target) {
        return username != null
                && (target.getUserCode().equalsIgnoreCase(username)
                        || target.getEmail().equalsIgnoreCase(username));
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
