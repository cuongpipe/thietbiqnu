package vn.qnu.edu.thietbiqnu.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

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
        String uri = request.getRequestURI();
        if (uri.startsWith("/logout") || uri.startsWith("/login")) {
            return true;
        }

        User user = userRepository.findByUserCode(auth.getName()).orElse(null);
        if (user == null || user.isAdminLocked()) {
            SecurityContextHolder.clearContext();
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            if (uri.contains("/api/") || uri.startsWith("/sse/")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            } else {
                response.sendRedirect("/login?locked");
            }
            return false;
        }

        if (auth instanceof OAuth2AuthenticationToken) {
            return true;
        }
        if (uri.startsWith("/change-password")) {
            return true;
        }
        if (user.isMustChangePassword()) {
            response.sendRedirect("/change-password?firstLogin");
            return false;
        }
        return true;
    }
}