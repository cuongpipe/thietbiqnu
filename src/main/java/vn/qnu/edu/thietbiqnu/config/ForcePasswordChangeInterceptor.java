package vn.qnu.edu.thietbiqnu.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Bộ chặn yêu cầu ép người dùng đổi mật khẩu ở lần đăng nhập đầu tiên khi MustChangePassword = true (UC15).
 */
@Component
@RequiredArgsConstructor
public class ForcePasswordChangeInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return true;
        }
        if (auth instanceof OAuth2AuthenticationToken) {
            return true;
        }

        String uri = request.getRequestURI();
        if (uri.startsWith("/change-password") || uri.startsWith("/logout") || uri.startsWith("/login")) {
            return true;
        }

        boolean mustChange = userRepository.findByUserCode(auth.getName())
                .map(user -> user.isMustChangePassword())
                .orElse(false);

        if (mustChange) {
            response.sendRedirect("/change-password?firstLogin");
            return false;
        }
        return true;
    }
}
