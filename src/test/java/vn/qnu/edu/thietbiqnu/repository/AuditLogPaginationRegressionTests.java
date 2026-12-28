package vn.qnu.edu.thietbiqnu.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.service.ReportService;

/**
 * Regression cho truy vấn phân trang AuditLogs: content query dùng LEFT JOIN FETCH a.user,
 * nên cần countQuery tường minh dùng LEFT JOIN a.user (không FETCH) và cùng predicate.
 * Chỉ chạy khi được chỉ định DB qnu_test_* cô lập qua -Dqnu.test.db.url.
 */
@EnabledIfSystemProperty(
        named = "qnu.test.db.url",
        matches = "jdbc:mysql://localhost:3306/qnu_test_[A-Za-z0-9_]+(?:\\?.*)?")
@SpringBootTest
@Transactional
class AuditLogPaginationRegressionTests {

    private static final String NO_MATCH = "no_such_token_xyz";

    @DynamicPropertySource
    static void useIsolatedTestDatabase(DynamicPropertyRegistry registry) {
        String url = System.getProperty("qnu.test.db.url");
        if (url == null || !url.matches("jdbc:mysql://localhost:3306/qnu_test_[A-Za-z0-9_]+(?:\\?.*)?")) {
            throw new IllegalStateException("qnu.test.db.url must point to a local qnu_test_* database.");
        }
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> System.getProperty("qnu.test.db.username", "root"));
        registry.add("spring.datasource.password", () -> System.getProperty("qnu.test.db.password", "root"));
    }

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private ReportService reportService;

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        auditLogRepository.deleteAll();
    }

    private Role role(String name) {
        return roleRepository.findByRoleName(name).orElseGet(() -> roleRepository.saveAndFlush(new Role(name)));
    }

    private User createUser(String code, String roleName) {
        return userRepository.findByUserCode(code).orElseGet(() -> {
            User u = new User();
            u.setUserCode(code);
            u.setFullName("User " + code);
            u.setEmail(code.toLowerCase() + "@qnu.edu.vn");
            u.setUserType("Student");
            u.setRole(role(roleName));
            u.setPasswordHash("hash");
            u.setMustChangePassword(false);
            return userRepository.saveAndFlush(u);
        });
    }

    private void seedLogs(User user, String action, String detailsPrefix, int count, LocalDateTime start) {
        List<AuditLog> logs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            AuditLog log = new AuditLog();
            log.setUser(user);
            log.setAction(action + "_" + (i % 5));
            log.setDetails(detailsPrefix + "_" + i);
            log.setTimestamp(start.plusMinutes(i));
            logs.add(log);
        }
        auditLogRepository.saveAllAndFlush(logs);
    }

    @Test
    void keywordMatchesActionDetailsAndUser() {
        User u = createUser("regression_user", "USER");
        seedLogs(u, "regression_action", "regression_details", 5, LocalDateTime.of(2026, 1, 1, 7, 0));

        Page<AuditLog> byAction = auditLogRepository.searchWithFilters("regression_action", null, null, Pageable.unpaged());
        assertThat(byAction.getTotalElements()).isEqualTo(5);
        assertThat(byAction.getContent()).allMatch(a -> a.getAction().startsWith("regression_action"));

        Page<AuditLog> byDetails = auditLogRepository.searchWithFilters("regression_details", null, null, Pageable.unpaged());
        assertThat(byDetails.getTotalElements()).isEqualTo(5);
        assertThat(byDetails.getContent()).allMatch(a -> a.getDetails().startsWith("regression_details"));

        Page<AuditLog> byUser = auditLogRepository.searchWithFilters("regression_user", null, null, Pageable.unpaged());
        assertThat(byUser.getTotalElements()).isEqualTo(5);
        assertThat(byUser.getContent()).allMatch(a -> "regression_user".equals(a.getUser().getUserCode()));

        Page<AuditLog> noMatch = auditLogRepository.searchWithFilters(NO_MATCH, null, null, PageRequest.of(0, 50));
        assertThat(noMatch.getContent()).isEmpty();
        assertThat(noMatch.getTotalElements()).isZero();
        assertThat(noMatch.getTotalPages()).isZero();
    }

    @Test
    void filtersByFromAndToDate() {
        User u = createUser("regression_date", "USER");
        seedLogs(u, "date_action", "date_details", 5, LocalDateTime.of(2026, 1, 1, 7, 0));
        seedLogs(u, "later_action", "later_details", 5, LocalDateTime.of(2026, 2, 1, 7, 0));

        LocalDateTime janStart = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime janEnd = LocalDateTime.of(2026, 1, 31, 23, 59, 59, 999_999_999);
        Page<AuditLog> jan = auditLogRepository.searchWithFilters(null, janStart, janEnd, Pageable.unpaged());
        assertThat(jan.getTotalElements()).isEqualTo(5);
        assertThat(jan.getContent()).allMatch(a -> a.getAction().startsWith("date_action"));

        LocalDateTime febStart = LocalDateTime.of(2026, 2, 1, 0, 0);
        LocalDateTime febEnd = LocalDateTime.of(2026, 2, 28, 23, 59, 59, 999_999_999);
        Page<AuditLog> feb = auditLogRepository.searchWithFilters(null, febStart, febEnd, Pageable.unpaged());
        assertThat(feb.getTotalElements()).isEqualTo(5);
        assertThat(feb.getContent()).allMatch(a -> a.getAction().startsWith("later_action"));

        Page<AuditLog> empty = auditLogRepository.searchWithFilters(
                null,
                LocalDateTime.of(2026, 3, 1, 0, 0),
                LocalDateTime.of(2026, 3, 31, 23, 59, 59, 999_999_999),
                Pageable.unpaged());
        assertThat(empty.getContent()).isEmpty();
        assertThat(empty.getTotalElements()).isZero();
    }

    @Test
    void pagedContentAndTotalAreCorrectWithAndWithoutResults() {
        User u = createUser("regression_page", "USER");
        seedLogs(u, "page_action", "page_details", 65, LocalDateTime.of(2026, 1, 1, 7, 0));

        Page<AuditLog> first = auditLogRepository.searchWithFilters(null, null, null, PageRequest.of(0, 50));
        assertThat(first.getTotalElements()).isEqualTo(65);
        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).hasSize(50);

        Page<AuditLog> second = auditLogRepository.searchWithFilters(null, null, null, PageRequest.of(1, 50));
        assertThat(second.getContent()).hasSize(15);
        assertThat(second.getTotalElements()).isEqualTo(65);

        assertThat(first.getContent().stream().map(AuditLog::getLogId).toList())
                .doesNotContainAnyElementsOf(second.getContent().stream().map(AuditLog::getLogId).toList());

        Page<AuditLog> empty = auditLogRepository.searchWithFilters(NO_MATCH, null, null, PageRequest.of(0, 50));
        assertThat(empty.getContent()).isEmpty();
        assertThat(empty.getTotalElements()).isZero();
        assertThat(empty.getTotalPages()).isZero();

        Page<AuditLog> viaService = reportService.searchAuditLogs(
                null, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1), 0, 50);
        assertThat(viaService.getTotalElements()).isEqualTo(65);
        assertThat(viaService.getContent()).hasSize(50);
    }

    @Test
    void pagedQueryWithFetchedUserAndFiltersReturnsTotalWithoutError() {
        User u = createUser("regression_paged", "USER");
        seedLogs(u, "paged_action", "paged_details", 40, LocalDateTime.of(2026, 1, 1, 7, 0));

        // Trước đây call này ném InvalidDataAccessResourceUsageException khi derive count query.
        Page<AuditLog> page = auditLogRepository.searchWithFilters(
                "paged_action",
                LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 1, 23, 59, 59, 999_999_999),
                PageRequest.of(0, 20));

        assertThat(page.getTotalElements()).isEqualTo(40);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(20);
        assertThat(page.getContent())
                .allMatch(a -> a.getUser() != null && "regression_paged".equals(a.getUser().getUserCode()));
    }

    @Test
    void countIncludesLogsWithNullUserWhenNoKeyword() {
        User u = createUser("regression_nulluser", "USER");
        seedLogs(u, "nulluser_action", "nulluser_details", 3, LocalDateTime.of(2026, 1, 1, 7, 0));

        AuditLog noUser = new AuditLog();
        noUser.setUser(null);
        noUser.setAction("null_user_action");
        noUser.setDetails("null_user_details");
        noUser.setTimestamp(LocalDateTime.of(2026, 1, 2, 7, 0));
        auditLogRepository.saveAndFlush(noUser);

        Page<AuditLog> all = auditLogRepository.searchWithFilters(null, null, null, PageRequest.of(0, 50));
        assertThat(all.getTotalElements()).isEqualTo(4);

        Page<AuditLog> keyword = auditLogRepository.searchWithFilters("null_user_action", null, null, PageRequest.of(0, 50));
        assertThat(keyword.getTotalElements()).isEqualTo(1);
        assertThat(keyword.getContent().get(0).getUser()).isNull();
    }

    @Test
    void adminReportsPageRendersAuditLogsAndPagination() throws Exception {
        User admin = createUser("regression_admin", "ADMIN");
        User u = createUser("regression_ui", "USER");
        seedLogs(u, "ui_action", "ui_details", 65, LocalDateTime.of(2026, 1, 1, 7, 0));

        mockMvc.perform(get("/admin/reports").with(user(admin.getUserCode()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("65 bản ghi")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang 1 / 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ui_details_64")));

        mockMvc.perform(get("/admin/reports").param("page", "1").with(user(admin.getUserCode()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang 2 / 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ui_details_0")));
    }

    @Test
    void auditPaginationLinksPreserveFiltersAndNewFilterStartsAtFirstPage() throws Exception {
        User admin = createUser("regression_links_admin", "ADMIN");
        User u = createUser("regression_links", "USER");
        seedLogs(u, "link_action", "link_details", 65, LocalDateTime.of(2026, 1, 1, 7, 0));

        mockMvc.perform(get("/admin/reports")
                        .param("roomId", "1")
                        .param("keyword", "link_action")
                        .param("fromDate", "2026-01-01")
                        .param("toDate", "2026-01-01")
                        .param("page", "1")
                        .with(user(admin.getUserCode()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang 2 / 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("keyword=link_action")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("fromDate=2026-01-01")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("toDate=2026-01-01")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("roomId=1")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("page=0")));

        mockMvc.perform(get("/admin/reports")
                        .param("roomId", "1")
                        .param("keyword", "link_action")
                        .param("fromDate", "2026-01-01")
                        .param("toDate", "2026-01-01")
                        .with(user(admin.getUserCode()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Trang 1 / 2")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("page=1")));
    }

    @Test
    void adminReportsPageShowsEmptyAuditState() throws Exception {
        User admin = createUser("regression_empty_admin", "ADMIN");

        mockMvc.perform(get("/admin/reports")
                        .param("keyword", NO_MATCH)
                        .with(user(admin.getUserCode()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("0 bản ghi")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Không có bản ghi nhật ký phù hợp.")));
    }
}