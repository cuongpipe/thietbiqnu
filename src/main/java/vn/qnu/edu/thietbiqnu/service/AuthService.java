package vn.qnu.edu.thietbiqnu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ xử lý xác thực tài khoản và đổi mật khẩu bắt buộc hoặc chủ động (UC15, FR-13.2).
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Lấy thông tin người dùng hiện tại theo mã định danh UserCode.
     */
    public User getByUserCode(String userCode) {
        return userRepository.findByUserCode(userCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản: " + userCode));
    }

    /**
     * Đổi mật khẩu tài khoản: bắt buộc đối chiếu mật khẩu cũ trước khi cập nhật mật khẩu mới (FR-13.2).
     */
    @Transactional
    public void changePassword(String userCode, String currentPassword, String newPassword, String confirmPassword) {
        User user = getByUserCode(userCode);

        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất 6 ký tự.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Xác nhận mật khẩu mới không khớp.");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu mới phải khác mật khẩu hiện tại.");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        user.setResetTokenHash(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        auditLogRepository.save(new AuditLog(
                user,
                "DOI_MAT_KHAU",
                "Tài khoản " + user.getUserCode() + " đã đổi mật khẩu thành công."
        ));
    }

    /**
     * Xác định đường dẫn trang chủ mặc định theo vai trò RBAC của người dùng.
     */
    public String getLandingUrl(User user) {
        String roleName = user.getRole().getRoleName();
        return switch (roleName) {
            case "ADMIN" -> "/admin/dashboard";
            case "STOREKEEPER" -> "/storekeeper/dashboard";
            case "TECHNICIAN" -> "/technician/dashboard";
            default -> "/user/dashboard";
        };
    }
}
