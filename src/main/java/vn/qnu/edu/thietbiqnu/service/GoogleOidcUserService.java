package vn.qnu.edu.thietbiqnu.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Restricts Google sign-in to verified email addresses already registered in Users.
 */
@Service
@RequiredArgsConstructor
public class GoogleOidcUserService extends OidcUserService {

    private static final String SIGN_IN_REJECTED = "Tài khoản Google chưa được cấp quyền đăng nhập hệ thống.";

    private final UserRepository userRepository;

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) {
        OidcUser googleUser = super.loadUser(userRequest);
        String email = googleUser.getEmail();
        Boolean emailVerified = googleUser.getAttribute("email_verified");

        if (!StringUtils.hasText(email) || !Boolean.TRUE.equals(emailVerified)) {
            throw signInRejected();
        }

        User user = userRepository.findByEmailIgnoreCase(email.trim())
                .filter(account -> !account.isAdminLocked())
                .orElseThrow(this::signInRejected);

        Map<String, Object> claims = new HashMap<>(googleUser.getClaims());
        claims.put("userCode", user.getUserCode());
        return new DefaultOidcUser(
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getRoleName())),
                googleUser.getIdToken(),
                new OidcUserInfo(claims),
                "userCode");
    }

    private OAuth2AuthenticationException signInRejected() {
        return new OAuth2AuthenticationException(new OAuth2Error("access_denied"), SIGN_IN_REJECTED);
    }
}
