package vn.qnu.edu.thietbiqnu.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.GoogleOidcUserService;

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
                        "/css/**", "/js/**", "/images/**", "/error/**").permitAll()
                .requestMatchers("/change-password", "/uploads/**").authenticated()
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
     */
    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (request, response, authentication) -> {
            User user = userRepository.findByUserCode(authentication.getName()).orElse(null);
            if (!(authentication instanceof org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken)
                    && user != null && user.isMustChangePassword()) {
                response.sendRedirect("/change-password?firstLogin");
                return;
            }
            String role = authentication.getAuthorities().iterator().next().getAuthority();
            String target = switch (role) {
                case "ROLE_ADMIN" -> "/admin/dashboard";
                case "ROLE_STOREKEEPER" -> "/storekeeper/dashboard";
                case "ROLE_TECHNICIAN" -> "/technician/dashboard";
                default -> "/user/dashboard";
            };
            response.sendRedirect(target);
        };
    }

    /**
     * Phân biệt lỗi khóa hành chính (IsAdminLocked) với lỗi sai thông tin đăng nhập (UC15).
     */
    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (request, response, exception) -> {
            if (exception instanceof LockedException) {
                response.sendRedirect("/login?locked");
            } else if (exception instanceof OAuth2AuthenticationException) {
                response.sendRedirect("/login?googleError");
            } else {
                response.sendRedirect("/login?error");
            }
        };
    }
}
