package vn.qnu.edu.thietbiqnu.config;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.GoogleOidcUserService;
import vn.qnu.edu.thietbiqnu.service.LoginAttemptService;

/**
 * Cấu hình Spring Security xác thực phiên HttpOnly, CSRF Token và phân quyền RBAC 04 vai trò (NFR-03).
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserRepository userRepository;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepository;
    private final GoogleOidcUserService googleOidcUserService;
    private final LoginAttemptService loginAttemptService;
    private final ObjectProvider<AuthService> authServiceProvider;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    /**
     * Thiết lập luật phân quyền đường dẫn theo vai trò, trang đăng nhập và trang lỗi 403.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry sessionRegistry) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/oauth2/**", "/login/oauth2/**",
                        "/css/**", "/js/**", "/images/**", "/error/**",
                        "/forgot-password", "/reset-password").permitAll()
                .requestMatchers("/change-password").authenticated()
                .requestMatchers("/incident-images/**").hasAnyRole("ADMIN", "TECHNICIAN", "USER")
                .requestMatchers("/sse/**").hasAnyRole("ADMIN", "STOREKEEPER", "TECHNICIAN", "USER")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/storekeeper/**").hasRole("STOREKEEPER")
                .requestMatchers("/technician/**").hasRole("TECHNICIAN")
                .requestMatchers("/user/**").hasRole("USER")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(authenticationSuccessHandler())
                .failureHandler(authenticationFailureHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .sessionManagement(session -> session
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry)
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/error/403")
            );

        if (clientRegistrationRepository.getIfAvailable() != null) {
            http.oauth2Login(oauth2 -> oauth2
                    .loginPage("/login")
                    .userInfoEndpoint(userInfo -> userInfo.oidcUserService(googleOidcUserService))
                    .successHandler(authenticationSuccessHandler())
                    .failureHandler(authenticationFailureHandler())
            );
        }

        return http.build();
    }

    /**
     * Điều hướng sau đăng nhập thành công: ép đổi mật khẩu nếu là lần đầu hoặc vào đúng dashboard theo vai trò.
     * Áp dụng đồng nhất cho cả đăng nhập mật khẩu và đăng nhập Google (không được bỏ qua cờ MustChangePassword).
     */
    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            String userCode = authentication.getName();
            if (loginAttemptService.isLocked(userCode)) {
                SecurityContextHolder.clearContext();
                HttpSession session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                String error = loginAttemptService.isCapacitySaturated()
                        ? "capacitySaturated"
                        : "passwordLocked=15min";
                response.sendRedirect("/login?error&" + error);
                return;
            }
            loginAttemptService.recordSuccess(userCode);
            User user = userRepository.findByUserCode(userCode).orElse(null);
            if (user != null && user.isMustChangePassword()) {
                response.sendRedirect("/change-password?firstLogin");
                return;
            }
            String target = authServiceProvider.getObject().getLandingUrl(user);
            response.sendRedirect(target);
        };
    }

    /**
     * Ghi nhận đăng nhập thất bại và dùng phản hồi chung để tránh tiết lộ tài khoản tồn tại.
     */
    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            String rawUsername = request.getParameter("username");
            String trimmed = rawUsername == null ? null : rawUsername.trim();
            User user = trimmed != null && !trimmed.isBlank()
                    ? userRepository.findByUserCode(trimmed).orElse(null)
                    : null;
            if (user != null) {
                loginAttemptService.recordFailure(user.getUserCode());
            }
            // Khi tài khoản đang khóa do quá số lần sai, trả cùng thông báo với success handler
            // để không phân biệt mật khẩu đúng/sai (LỖI 1).
            if (user != null && loginAttemptService.isLocked(user.getUserCode())) {
                String error = loginAttemptService.isCapacitySaturated()
                        ? "capacitySaturated"
                        : "passwordLocked=15min";
                response.sendRedirect("/login?error&" + error);
                return;
            }
            if (exception instanceof OAuth2AuthenticationException) {
                response.sendRedirect("/login?googleError");
            } else {
                response.sendRedirect("/login?error");
            }
        };
    }
}
