package vn.qnu.edu.thietbiqnu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.PasswordResetService;

@SpringBootTest
class PasswordResetConcurrencyTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private EntityManager entityManager;

    @Test
    void onlyOneConcurrentRequestCanConsumeResetToken() throws Exception {
        TransactionTemplate transactions = new TransactionTemplate(transactionManager);
        String rawToken = "single-use-" + UUID.randomUUID();
        String userCode = "RACE-" + UUID.randomUUID();
        Integer userId = transactions.execute(status -> {
            Role userRole = roleRepository.findByRoleName("USER").orElseThrow();
            User user = new User();
            user.setUserCode(userCode);
            user.setFullName("Reset concurrency test");
            user.setEmail(UUID.randomUUID() + "@example.test");
            user.setPasswordHash(passwordEncoder.encode("old-password"));
            user.setRole(userRole);
            user.setUserType("Student");
            user.setResetTokenHash(PasswordResetService.sha256Hex(rawToken));
            user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(20));
            return userRepository.saveAndFlush(user).getUserId();
        });

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<String>> requests = new ArrayList<>();
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        try {
            for (int i = 0; i < 2; i++) {
                requests.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    MvcResult result = mockMvc.perform(post("/reset-password")
                                    .param("token", rawToken)
                                    .param("newPassword", "replacement-password")
                                    .param("confirmPassword", "replacement-password")
                                    .with(csrf()))
                            .andReturn();
                    return result.getResponse().getRedirectedUrl();
                }));
            }
            assertThat(ready.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<String> redirects = List.of(requests.get(0).get(), requests.get(1).get());
            assertThat(redirects).containsExactlyInAnyOrder("/login", "/forgot-password");
        } finally {
            start.countDown();
            executor.shutdown();
            if (!executor.awaitTermination(30, java.util.concurrent.TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
            transactions.executeWithoutResult(status -> {
                entityManager.createQuery("DELETE FROM AuditLog a WHERE a.user.userId = :userId")
                        .setParameter("userId", userId)
                        .executeUpdate();
                userRepository.deleteById(userId);
            });
        }
    }
}
