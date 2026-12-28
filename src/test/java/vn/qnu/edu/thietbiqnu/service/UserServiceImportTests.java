package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import vn.qnu.edu.thietbiqnu.service.SessionRevocationService;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceImportTests {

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

    @Test
    void reportsMissingColumnsInvalidUserTypeAndDuplicateCodes() throws Exception {
        Role userRole = new Role("USER");
        when(roleRepository.findByRoleName("USER")).thenReturn(java.util.Optional.of(userRole));
        when(userRepository.findAllByUserCodeInIgnoreCase(any())).thenReturn(List.of());
        when(userRepository.findAllByEmailInIgnoreCase(any())).thenReturn(List.of());
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String csv = "\uFEFFUserCode,FullName,Email,UserType\n"
                + "U1,Alice,a1@qnu.edu.vn,Student\n"
                + "U2,\"Bob, Jr\",b2@qnu.edu.vn,Lecturer\n"
                + "U3,Charlie,c3@qnu.edu.vn,Faculty\n"
                + "U4,Delta,d4@qnu.edu.vn\n"
                + "U5,Epsilon,e5@qnu.edu.vn,Student\n"
                + "U5,Epsilon2,e6@qnu.edu.vn,Student\n";

        MockMultipartFile file = new MockMultipartFile("file", "import.csv", "text/csv",
                csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        UserService service = new UserService(userRepository, roleRepository, auditLogRepository,
                passwordEncoder, sessionRevocationService, sseService);
        UserService.ImportResult result = service.importUsersFromFile(file, "ADMIN01");

        assertThat(result.importedCount()).isEqualTo(3);
        assertThat(result.errors())
                .anyMatch(e -> e.contains("Dòng 4") && e.contains("UserType"))
                .anyMatch(e -> e.contains("Dòng 5") && e.contains("Thiếu cột"))
                .anyMatch(e -> e.contains("Dòng 7") && e.contains("Trùng mã tài khoản"));
    }

    @Test
    void malformedCsvIsRejectedBeforeAnyUserIsSaved() {
        UserService service = new UserService(userRepository, roleRepository, auditLogRepository,
                passwordEncoder, sessionRevocationService, sseService);
        String csv = "UserCode,FullName,Email,UserType\nU1,\"Alice\"x,a@qnu.edu.vn,Student\n";
        MockMultipartFile file = new MockMultipartFile("file", "import.csv", "text/csv",
                csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.importUsersFromFile(file, "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sau dấu nháy đóng");
        verify(userRepository, never()).save(any(User.class));
    }
}
