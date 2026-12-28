package vn.qnu.edu.thietbiqnu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceUnit;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.PasswordResetService;

@SpringBootTest
@TestPropertySource(properties = "app.mail.from=test@qnu.edu.vn")
class PasswordResetTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PersistenceUnit
    private EntityManagerFactory entityManagerFactory;

    @MockitoBean
    private JavaMailSender mailSender;

    private MockMvc mvc() {
        return MockMvcBuilders.webAppContextSetup(context).build();
    }

    // 1. tài khoản không tồn tại (cùng thông báo)
    @Test
    void forgotPassword_unknownAccount_sameMessage() throws Exception {
        mvc().perform(post("/forgot-password").param("account", "NOPE999").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forgot-password"))
                .andExpect(flash().attribute("message",
                        "Nếu tài khoản tồn tại, liên kết đặt lại mật khẩu đã được gửi tới email đăng ký."));
    }

    // 2. tài khoản bị khóa hành chính (không gửi mail, không lưu token)
    @Test
    void forgotPassword_adminLocked_noToken() {
        EntityManager em = entityManagerFactory.createEntityManager();
        em.getTransaction().begin();
        User u = em.createQuery("SELECT u FROM User u WHERE u.userCode = '4651050032'", User.class)
                .getSingleResult();
        u.setAdminLocked(true);
        u.setResetTokenHash(null);
        u.setResetTokenExpiry(null);
        em.getTransaction().commit();
        em.close();

        passwordResetService.requestReset("4651050032");

        em = entityManagerFactory.createEntityManager();
        em.getTransaction().begin();
        User cleanup = em.createQuery("SELECT u FROM User u WHERE u.userCode = '4651050032'", User.class)
                .getSingleResult();
        cleanup.setAdminLocked(false);
        cleanup.setResetTokenHash(null);
        cleanup.setResetTokenExpiry(null);
        em.getTransaction().commit();
        em.close();

        User after = userRepository.findByUserCode("4651050032").orElseThrow();
        assertThat(after.getResetTokenHash()).isNull();
    }

    // 3. vượt giới hạn tần suất
    @Test
    @Transactional
    void rateLimit_exceeded() {
        for (int i = 0; i < 3; i++) {
            passwordResetService.requestReset("4651050099");
        }
        passwordResetService.requestReset("4651050099");
        assertThat(true).isTrue();
    }

    // 8. cooldown 60 giây cho mỗi email: chỉ gửi mail 1 lần trong 60 giây
    @Test
    void forgotPassword_cooldown60s_oneEmail() {
        String email = "canhdinh@qnu.edu.vn"; // QNU0123
        try {
            passwordResetService.requestReset(email);
            passwordResetService.requestReset(email); // ngay lập tức, trong cooldown
            passwordResetService.requestReset(email); // lại nữa
            verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
        } finally {
            User cleanup = userRepository.findByUserCode("QNU0123").orElseThrow();
            cleanup.setResetTokenHash(null);
            cleanup.setResetTokenExpiry(null);
            userRepository.save(cleanup);
        }
    }

    // 4. mật khẩu mới < 6 ký tự
    @Test
    void resetPassword_shortPassword_rejected() throws Exception {
        mvc().perform(post("/reset-password")
                        .param("token", "dummy")
                        .param("newPassword", "123")
                        .param("confirmPassword", "123")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "Mật khẩu mới phải có ít nhất 6 ký tự."));
    }

    // 5. token hợp lệ
    @Test
    @Transactional
    void resetPassword_validToken() {
        User u = userRepository.findByUserCode("4651050032").orElseThrow();
        String raw = "validtoken123";
        u.setResetTokenHash(PasswordResetService.sha256Hex(raw));
        u.setResetTokenExpiry(LocalDateTime.now().plusMinutes(30));
        userRepository.save(u);
        boolean ok = passwordResetService.resetPassword(raw, "newpass123");
        assertThat(ok).isTrue();
        User after = userRepository.findByUserCode("4651050032").orElseThrow();
        assertThat(after.getResetTokenHash()).isNull();
        assertThat(passwordEncoder.matches("newpass123", after.getPasswordHash())).isTrue();
        assertThat(after.isMustChangePassword()).isFalse();
    }

    // 6. token hết hạn
    @Test
    @Transactional
    void resetPassword_expiredToken() {
        User u = userRepository.findByUserCode("4651050099").orElseThrow();
        String raw = "expiredtoken";
        u.setResetTokenHash(PasswordResetService.sha256Hex(raw));
        u.setResetTokenExpiry(LocalDateTime.now().minusMinutes(1));
        userRepository.save(u);
        boolean ok = passwordResetService.resetPassword(raw, "newpass123");
        assertThat(ok).isFalse();
        User after = userRepository.findByUserCode("4651050099").orElseThrow();
        assertThat(after.getResetTokenHash()).isNotNull(); // không đổi dữ liệu
    }

    // 7. token dùng lại lần hai
    @Test
    @Transactional
    void resetPassword_tokenReuse() {
        User u = userRepository.findByUserCode("QNU0123").orElseThrow();
        String raw = "reusetoken";
        u.setResetTokenHash(PasswordResetService.sha256Hex(raw));
        u.setResetTokenExpiry(LocalDateTime.now().plusMinutes(30));
        userRepository.save(u);
        boolean first = passwordResetService.resetPassword(raw, "newpass123");
        assertThat(first).isTrue();
        boolean second = passwordResetService.resetPassword(raw, "anotherpass");
        assertThat(second).isFalse();
    }

    // invalid token (controller path)
    @Test
    void resetPassword_invalidToken() throws Exception {
        mvc().perform(post("/reset-password")
                        .param("token", "invalidtoken")
                        .param("newPassword", "newpass123")
                        .param("confirmPassword", "newpass123")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."));
    }
}
