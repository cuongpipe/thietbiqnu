package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.test.util.ReflectionTestUtils;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceCommitEmailTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Test
    void emailDuocGuiSauKhiCommit() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            PasswordResetRateLimiter rateLimiter = mock(vn.qnu.edu.thietbiqnu.service.PasswordResetRateLimiter.class);
            when(rateLimiter.allow("SV01")).thenReturn(true);
            setupUserFound("SV01", "sv01@qnu.edu.vn");

            PasswordResetService svc = new PasswordResetService(
                    userRepository, mock(org.springframework.security.crypto.password.PasswordEncoder.class),
                    mock(vn.qnu.edu.thietbiqnu.service.LoginAttemptService.class),
                    mock(vn.qnu.edu.thietbiqnu.service.SessionRevocationService.class),
                    auditLogRepository,
                    rateLimiter,
                    mock(vn.qnu.edu.thietbiqnu.service.SseService.class),
                    Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                    mailSender);

            ReflectionTestUtils.setField(svc, "mailFrom", "test@qnu.edu.vn");

            svc.requestReset("SV01");

            assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(1);
            TransactionSynchronization sync = TransactionSynchronizationManager.getSynchronizations().get(0);
            sync.afterCommit();

            verify(mailSender, times(1)).send(any(org.springframework.mail.SimpleMailMessage.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void emailKhongDuocGuiKhiRollback() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            PasswordResetRateLimiter rateLimiter = mock(vn.qnu.edu.thietbiqnu.service.PasswordResetRateLimiter.class);
            when(rateLimiter.allow("SV01")).thenReturn(true);
            setupUserFound("SV01", "sv01@qnu.edu.vn");

            PasswordResetService svc = new PasswordResetService(
                    userRepository, mock(org.springframework.security.crypto.password.PasswordEncoder.class),
                    mock(vn.qnu.edu.thietbiqnu.service.LoginAttemptService.class),
                    mock(vn.qnu.edu.thietbiqnu.service.SessionRevocationService.class),
                    auditLogRepository,
                    rateLimiter,
                    mock(vn.qnu.edu.thietbiqnu.service.SseService.class),
                    Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                    mailSender);

            svc.requestReset("SV01");

            assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(1);
            TransactionSynchronization sync = TransactionSynchronizationManager.getSynchronizations().get(0);
            sync.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

            verify(mailSender, never()).send(any(org.springframework.mail.SimpleMailMessage.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void taiKhongTonTaiKhongDangKyDongBoGoiMail() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            when(userRepository.findByUserCode("UNKNOWN")).thenReturn(Optional.empty());
            when(userRepository.findByEmailIgnoreCase("UNKNOWN")).thenReturn(Optional.empty());

            PasswordResetService svc = new PasswordResetService(
                    userRepository, mock(org.springframework.security.crypto.password.PasswordEncoder.class),
                    mock(vn.qnu.edu.thietbiqnu.service.LoginAttemptService.class),
                    mock(vn.qnu.edu.thietbiqnu.service.SessionRevocationService.class),
                    auditLogRepository,
                    mock(vn.qnu.edu.thietbiqnu.service.PasswordResetRateLimiter.class),
                    mock(vn.qnu.edu.thietbiqnu.service.SseService.class),
                    Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
                    mailSender);

            svc.requestReset("UNKNOWN");

            assertThat(TransactionSynchronizationManager.getSynchronizations()).isEmpty();
            verify(mailSender, never()).send(any(org.springframework.mail.SimpleMailMessage.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private void setupUserFound(String userCode, String email) {
        User user = new User();
        user.setUserCode(userCode);
        user.setEmail(email);
        user.setFullName("Test User");
        user.setAdminLocked(false);
        when(userRepository.findByUserCode(userCode)).thenReturn(Optional.of(user));
    }
}
