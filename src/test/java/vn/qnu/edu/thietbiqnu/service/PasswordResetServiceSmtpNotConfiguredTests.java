package vn.qnu.edu.thietbiqnu.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.PasswordResetRateLimiter;
import vn.qnu.edu.thietbiqnu.service.SessionRevocationService;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceSmtpNotConfiguredTests {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private LoginAttemptService loginAttemptService;
    @Mock
    private SessionRevocationService sessionRevocationService;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private PasswordResetRateLimiter rateLimiter;
    @Mock
    private SseService sseService;

    @Test
    void requestResetForExistingUserDoesNotSendWhenSmtpNotConfigured() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            User user = new User();
            user.setUserCode("TEST001");
            user.setEmail("test001@qnu.edu.vn");
            user.setFullName("Test User");
            user.setAdminLocked(false);

            when(userRepository.findByUserCode("TEST001")).thenReturn(java.util.Optional.of(user));
            when(rateLimiter.allow("TEST001")).thenReturn(true);

            PasswordResetService service = new PasswordResetService(userRepository, passwordEncoder,
                    loginAttemptService, sessionRevocationService, auditLogRepository, rateLimiter, sseService,
                    Clock.systemUTC(), null);

            service.requestReset("TEST001");

            verify(userRepository).save(any(User.class));
            verify(userRepository, never()).findByResetTokenHash(any());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
