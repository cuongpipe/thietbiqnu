package vn.qnu.edu.thietbiqnu.service;

import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import vn.qnu.edu.thietbiqnu.entity.User;

/**
 * Thu hồi các session đang hoạt động của một tài khoản.
 * Được chia sẻ giữa {@link UserService} và {@link vn.qnu.edu.thietbiqnu.service.PasswordResetService}
 * để tránh trùng lặp logic.
 */
@Component
public class SessionRevocationService {

    private final SessionRegistry sessionRegistry;

    public SessionRevocationService(SessionRegistry sessionRegistry) {
        this.sessionRegistry = sessionRegistry;
    }

    public void expireActiveSessions(User target) {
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
}
