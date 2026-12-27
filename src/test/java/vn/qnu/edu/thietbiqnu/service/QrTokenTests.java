package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@SpringBootTest
@Transactional
class QrTokenTests {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private ShiftConfigRepository shiftConfigRepository;

    @Autowired
    private QrCodeService qrCodeService;

    @Autowired
    private BorrowService borrowService;

    private User makeUser(String code, String qrToken) {
        Role userRole = roleRepository.findByRoleName("USER").orElseThrow();
        User u = new User();
        u.setUserCode(code);
        u.setFullName("Test " + code);
        u.setEmail(code + "@qnu.edu.vn");
        u.setUserType("Student");
        u.setRole(userRole);
        u.setPasswordHash("hash");
        u.setMustChangePassword(false);
        u.setQrToken(qrToken);
        return userRepository.save(u);
    }

    @Test
    void parseUserQr_NewFormat_returnsUserCodeAndToken() {
        QrCodeService.UserQr qr = qrCodeService.parseUserQr("USR-4651050032-AB23CD45");
        assertThat(qr.userCode()).isEqualTo("4651050032");
        assertThat(qr.qrToken()).isEqualTo("AB23CD45");
    }

    @Test
    void parseUserQr_OldFormatWithoutToken_returnsNullToken() {
        QrCodeService.UserQr qr = qrCodeService.parseUserQr("USR-4651050032");
        assertThat(qr.userCode()).isEqualTo("4651050032");
        assertThat(qr.qrToken()).isNull();
    }

    @Test
    void parseUserQr_BlankInput_throws() {
        assertThatThrownBy(() -> qrCodeService.parseUserQr(""))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> qrCodeService.parseUserQr("   "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parseUserQr_InvalidPrefix_throws() {
        assertThatThrownBy(() -> qrCodeService.parseUserQr("XYZ-4651050032-AB12CD34"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parseUserQr_UrlWithPath_extractsLastSegment() {
        QrCodeService.UserQr qr = qrCodeService.parseUserQr("https://qnu.edu.vn/qr/USR-4651050032-AB23CD45");
        assertThat(qr.userCode()).isEqualTo("4651050032");
        assertThat(qr.qrToken()).isEqualTo("AB23CD45");
    }

    @Test
    void accountQrContent_NewFormat_includesToken() {
        User u = makeUser("TEST-QR-U1", "AB23CD45");
        assertThat(u.getAccountQrContent()).isEqualTo("USR-TEST-QR-U1-AB23CD45");
    }

    @Test
    void accountQrContent_NullToken_legacyFormat() {
        User u = makeUser("TEST-QR-U2", null);
        assertThat(u.getAccountQrContent()).isEqualTo("USR-TEST-QR-U2");
    }

    @Test
    void generateQrToken_EightChars_alphanumeric() {
        String token = UserService.generateQrToken();
        assertThat(token).hasSize(8);
        assertThat(token).matches("^[A-HJ-NP-Z2-9]{8}$");
    }

    @Test
    void inspectUserForCounter_CorrectToken_succeeds() {
        User u = makeUser("TEST-QR-U3", "AB23CD45");
        BorrowService.UserScanInfo info = borrowService.inspectUserForCounter("USR-TEST-QR-U3-AB23CD45");
        assertThat(info.userCode()).isEqualTo("TEST-QR-U3");
    }

    @Test
    void inspectUserForCounter_WrongToken_throws() {
        User u = makeUser("TEST-QR-U4", "AB23CD45");
        assertThatThrownBy(() -> borrowService.inspectUserForCounter("USR-TEST-QR-U4-XY99ZZ88"))
                .isInstanceOf(IllegalArgumentException.class)
                .message().contains("không hợp lệ");
    }

    @Test
    void inspectUserForCounter_MissingTokenOnTokenizedUser_throws() {
        User u = makeUser("TEST-QR-U5", "AB23CD45");
        assertThatThrownBy(() -> borrowService.inspectUserForCounter("USR-TEST-QR-U5"))
                .isInstanceOf(IllegalArgumentException.class)
                .message().contains("thiếu mã token");
    }

    @Test
    void inspectUserForCounter_TokenizedFormat_OnNullTokenUser_succeeds() {
        User u = makeUser("TEST-QR-U6", null);
        BorrowService.UserScanInfo info = borrowService.inspectUserForCounter("USR-TEST-QR-U6");
        assertThat(info.userCode()).isEqualTo("TEST-QR-U6");
    }

    @Test
    void borrowDeviceAt_WrongToken_throws() {
        ShiftConfig shift = new ShiftConfig();
        shift.setShiftName("Ca 24/7 test");
        shift.setStartTime(LocalTime.MIDNIGHT);
        shift.setEndTime(LocalTime.MAX);
        shiftConfigRepository.save(shift);

        Category rotating = new Category("Test rotating", "ROTATING");
        categoryRepository.save(rotating);
        Room room = roomRepository.findAll().get(0);

        Device device = new Device();
        device.setDeviceId("DEV-QR-TOKEN-TEST");
        device.setDeviceName("Thiết bị test token");
        device.setCategory(rotating);
        device.setRoom(room);
        device.setStatus("Ready");
        deviceRepository.save(device);

        makeUser("TEST-QR-BORROW", "AB23CD45");

        assertThatThrownBy(() -> borrowService.borrowDeviceAt(
                "DEV-QR-TOKEN-TEST", "USR-TEST-QR-BORROW-XY99ZZ88", "KHO01",
                LocalDateTime.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không hợp lệ");
    }

    @Test
    void findByQrToken_returnsUser() {
        User u = makeUser("TEST-QR-U7", "UNIQTOKEN7");
        Optional<User> found = userRepository.findByQrToken("UNIQTOKEN7");
        assertThat(found).isPresent();
        assertThat(found.get().getUserCode()).isEqualTo("TEST-QR-U7");
    }
}
