package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceValidationTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private SessionRevocationService sessionRevocationService;

    @Mock
    private SseService sseService;

    @InjectMocks
    private UserService userService;

    private Role userRole() {
        Role role = new Role();
        role.setRoleName("USER");
        return role;
    }

    @Test
    @DisplayName("Create user rejects invalid email format")
    void createUserEmailSaiDinhDangBiTuChoi() {
        assertThatThrownBy(() ->
                userService.createUser("SV01", "Nguyen Van A", "not-an-email", "QNU@SV01", "USER", "Student", true, "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email không đúng định dạng");
    }

    @Test
    @DisplayName("Create user rejects user code over 50 characters")
    void createUserUserCodeQuaDaiBiTuChoi() {
        assertThatThrownBy(() ->
                userService.createUser("A".repeat(51), "Nguyen Van A", "sv01@qnu.edu.vn", "QNU@SV01", "USER", "Student", true, "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Mã tài khoản không được vượt quá 50");
    }

    @Test
    @DisplayName("Create user rejects full name over 100 characters")
    void createUserFullNameQuaDaiBiTuChoi() {
        assertThatThrownBy(() ->
                userService.createUser("SV01", "A".repeat(101), "sv01@qnu.edu.vn", "QNU@SV01", "USER", "Student", true, "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Họ tên không được vượt quá 100");
    }

    @Test
    @DisplayName("Create user rejects email over 100 characters")
    void createUserEmailQuaDaiBiTuChoi() {
        assertThatThrownBy(() ->
                userService.createUser("SV01", "Nguyen Van A", "A".repeat(101) + "@qnu.edu.vn", "QNU@SV01", "USER", "Student", true, "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email không được vượt quá 100");
    }

    @Test
    @DisplayName("Update user rejects invalid email format")
    void updateUserEmailSaiDinhDangBiTuChoi() {
        User target = new User();
        target.setUserCode("SV01");
        target.setFullName("Nguyen Van A");
        target.setEmail("sv01@qnu.edu.vn");
        Role role = new Role();
        role.setRoleName("USER");
        target.setRole(role);
        when(userRepository.findById(1)).thenReturn(java.util.Optional.of(target));

        assertThatThrownBy(() ->
                userService.updateUser(1, "Nguyen Van A", "not-an-email", "Student", "USER", null, false, "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Email không đúng định dạng");
    }

    @Test
    @DisplayName("Import user error lines do not affect other lines")
    void importUserLoiCoSoDongKhongMatDongKhac() {
        String csv = "UserCode,FullName,Email,UserType\n"
                + "SV01,Nguyen Van A,sv01@qnu.edu.vn,Student\n"
                + "SV02,Nguyen Van B,not-an-email,Student\n"
                + "SV03,Nguyen Van C,sv03@qnu.edu.vn,Student\n";
        MockMultipartFile file = new MockMultipartFile("users.csv", "users.csv", "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        Role userRole = new Role();
        userRole.setRoleName("USER");
        when(roleRepository.findByRoleName("USER")).thenReturn(Optional.of(userRole));

        UserService.ImportResult result = userService.importUsersFromFile(file, "ADMIN01");

        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().get(0)).contains("Dòng 3");
        assertThat(result.importedCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Import user type too long causes error")
    void importUserUserTypeQuaDaiBiLoi() {
        String csv = "UserCode,FullName,Email,UserType\n"
                + "SV01,Nguyen Van A,sv01@qnu.edu.vn," + "A".repeat(21) + "\n";
        MockMultipartFile file = new MockMultipartFile("users.csv", "users.csv", "text/csv", csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        Role userRole = new Role();
        userRole.setRoleName("USER");
        when(roleRepository.findByRoleName("USER")).thenReturn(Optional.of(userRole));

        UserService.ImportResult result = userService.importUsersFromFile(file, "ADMIN01");

        assertThat(result.errors()).hasSize(1);
        assertThat(result.errors().get(0)).contains("Dòng 2");
        assertThat(result.importedCount()).isEqualTo(0);
    }
}
