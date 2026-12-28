package vn.qnu.edu.thietbiqnu.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.GoogleOidcUserService;
import vn.qnu.edu.thietbiqnu.service.LoginAttemptService;

class SecurityConfigLoginAttemptTests {

    @Test
    void unknownAndLockedAccountsReceiveTheSameGenericFailureResponse() throws Exception {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        LoginAttemptService loginAttemptService = org.mockito.Mockito.mock(LoginAttemptService.class);
        SecurityConfig securityConfig = securityConfig(userRepository, loginAttemptService);
        when(userRepository.findByUserCode("random-unknown-user")).thenReturn(java.util.Optional.empty());
        User lockedUser = new User();
        lockedUser.setUserCode("locked-account");
        when(userRepository.findByUserCode("locked-account")).thenReturn(java.util.Optional.of(lockedUser));
        when(loginAttemptService.recordFailure("locked-account")).thenReturn(true);

        AuthenticationFailureHandler handler = securityConfig.authenticationFailureHandler();
        MockHttpServletResponse unknownResponse = failedLogin(
                handler, "random-unknown-user", new BadCredentialsException("Invalid credentials"));
        MockHttpServletResponse fifthFailureResponse = failedLogin(
                handler, "locked-account", new BadCredentialsException("Invalid credentials"));
        MockHttpServletResponse lockedResponse = failedLogin(
                handler, "locked-account", new LockedException("Account is locked"));

        assertThat(unknownResponse.getRedirectedUrl()).isEqualTo("/login?error");
        assertThat(fifthFailureResponse.getRedirectedUrl()).isEqualTo(unknownResponse.getRedirectedUrl());
        assertThat(lockedResponse.getRedirectedUrl()).isEqualTo(unknownResponse.getRedirectedUrl());
        assertThat(loginErrorNotice()).contains("th:if=\"${param.error}\"")
                .contains("Mã tài khoản hoặc mật khẩu không chính xác.");
        verify(loginAttemptService, org.mockito.Mockito.never()).recordFailure("random-unknown-user");
        verify(loginAttemptService, org.mockito.Mockito.times(2)).recordFailure("locked-account");
    }

    @Test
    void failureHandlerRecordsFailureUnderCanonicalUserCodeForDiacriticVariant() throws Exception {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        LoginAttemptService loginAttemptService = new LoginAttemptService();
        SecurityConfig securityConfig = securityConfig(userRepository, loginAttemptService);

        User canonical = new User();
        canonical.setUserCode("QNU0123");
        when(userRepository.findByUserCode("QNU0123")).thenReturn(java.util.Optional.of(canonical));
        when(userRepository.findByUserCode("QNÚ0123")).thenReturn(java.util.Optional.of(canonical));
        when(userRepository.findByUserCode("QNú0123")).thenReturn(java.util.Optional.of(canonical));
        when(userRepository.findByUserCode("Qnu0123")).thenReturn(java.util.Optional.of(canonical));

        AuthenticationFailureHandler handler = securityConfig.authenticationFailureHandler();
        String[] variants = {"QNU0123", "QNÚ0123", "QNú0123", "Qnu0123", "QNU0123 "};
        for (String variant : variants) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setParameter("username", variant);
            MockHttpServletResponse response = new MockHttpServletResponse();
            handler.onAuthenticationFailure(request, response, new BadCredentialsException("Invalid credentials"));
        }

        assertThat(loginAttemptService.failedCount("QNU0123")).isEqualTo(5);
        assertThat(loginAttemptService.isLocked("QNU0123")).isTrue();
    }

    @Test
    void saturatedStoreBlocksSuccessAfterNewKnownAccountFailure() throws Exception {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        LoginAttemptService loginAttemptService = new LoginAttemptService();
        SecurityConfig securityConfig = securityConfig(userRepository, loginAttemptService);
        String newAccount = "new-known-account";
        User knownUser = new User();
        knownUser.setUserCode(newAccount);
        when(userRepository.findByUserCode(newAccount)).thenReturn(java.util.Optional.of(knownUser));

        int account = 0;
        while (!loginAttemptService.isCapacitySaturated() && account < 20_000) {
            String userCode = "locked-user-" + account;
            for (int failure = 0; failure < LoginAttemptService.MAX_FAILED_ATTEMPTS; failure++) {
                loginAttemptService.recordFailure(userCode);
            }
            account++;
        }

        assertThat(loginAttemptService.isCapacitySaturated()).isTrue();
        MockHttpServletRequest failedRequest = new MockHttpServletRequest();
        failedRequest.setParameter("username", newAccount);
        MockHttpServletResponse failedResponse = new MockHttpServletResponse();
        AuthenticationFailureHandler failureHandler = securityConfig.authenticationFailureHandler();
        failureHandler.onAuthenticationFailure(
                failedRequest, failedResponse, new BadCredentialsException("Invalid credentials"));
        assertThat(failedResponse.getRedirectedUrl()).isEqualTo("/login?error&capacitySaturated");

        MockHttpServletRequest successfulRequest = new MockHttpServletRequest();
        MockHttpServletResponse successfulResponse = new MockHttpServletResponse();
        AuthenticationSuccessHandler successHandler = securityConfig.authenticationSuccessHandler();
        successHandler.onAuthenticationSuccess(
                successfulRequest,
                successfulResponse,
                new UsernamePasswordAuthenticationToken(
                        newAccount, "password", List.of(new SimpleGrantedAuthority("ROLE_USER"))));

        assertThat(successfulResponse.getRedirectedUrl()).isEqualTo("/login?error&capacitySaturated");
        assertThat(loginAttemptService.isLocked("locked-user-0")).isTrue();
        SecurityContextHolder.clearContext();
    }

    @Test
    void usernameWithLeadingSpaceIsTrimmedBeforeRecordingFailure() throws Exception {
        UserRepository userRepository = org.mockito.Mockito.mock(UserRepository.class);
        LoginAttemptService loginAttemptService = org.mockito.Mockito.mock(LoginAttemptService.class);
        SecurityConfig securityConfig = securityConfig(userRepository, loginAttemptService);

        User user = new User();
        user.setUserCode("QNU0123");
        when(userRepository.findByUserCode("QNU0123")).thenReturn(java.util.Optional.of(user));

        AuthenticationFailureHandler handler = securityConfig.authenticationFailureHandler();
        for (int i = 0; i < LoginAttemptService.MAX_FAILED_ATTEMPTS; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setParameter("username", " QNU0123");
            MockHttpServletResponse response = new MockHttpServletResponse();
            handler.onAuthenticationFailure(request, response, new BadCredentialsException("Invalid credentials"));
        }

        verify(loginAttemptService, org.mockito.Mockito.times(LoginAttemptService.MAX_FAILED_ATTEMPTS))
                .recordFailure("QNU0123");
    }

    private SecurityConfig securityConfig(UserRepository userRepository,
                                          LoginAttemptService loginAttemptService) {
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        ObjectProvider<ClientRegistrationRepository> clientRegistrations =
                beanFactory.getBeanProvider(ClientRegistrationRepository.class);
        ObjectProvider<AuthService> authServices = beanFactory.getBeanProvider(AuthService.class);
        return new SecurityConfig(
                userRepository,
                clientRegistrations,
                org.mockito.Mockito.mock(GoogleOidcUserService.class),
                loginAttemptService,
                authServices);
    }

    private MockHttpServletResponse failedLogin(AuthenticationFailureHandler handler,
                                                String username,
                                                org.springframework.security.core.AuthenticationException failure)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setParameter("username", username);
        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationFailure(request, response, failure);
        return response;
    }

    private String loginErrorNotice() throws Exception {
        try (var stream = getClass().getClassLoader().getResourceAsStream("templates/auth/login.html")) {
            assertThat(stream).isNotNull();
            return new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }
}
