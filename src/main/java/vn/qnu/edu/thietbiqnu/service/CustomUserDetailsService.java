package vn.qnu.edu.thietbiqnu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ nạp thông tin xác thực người dùng cho Spring Security từ bảng Users (UC15).
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Tải tài khoản theo UserCode và kiểm tra trạng thái khóa hành chính (IsAdminLocked).
     * Lưu ý: Tài khoản khóa quyền mượn 3-Strike (IsBorrowLocked) vẫn được phép đăng nhập (BR-04).
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String userCode = username == null ? "" : username.trim();
        User user = userRepository.findByUserCode(userCode)
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản: " + userCode));

        return org.springframework.security.core.userdetails.User.withUsername(user.getUserCode())
                .password(user.getPasswordHash())
                .roles(user.getRole().getRoleName())
                .accountLocked(user.isAdminLocked())
                .build();
    }
}
