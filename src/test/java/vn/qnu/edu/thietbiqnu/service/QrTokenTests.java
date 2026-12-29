package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.time.LocalTime;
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
    void generateQrToken_TwelveChars_alphanumeric() {
        String token = UserService.generateQrToken();
        assertThat(token).hasSize(12);
        assertThat(token).matches("^[A-HJ-NP-Z2-9]{12}$");
    }

    @Test
    void accountQrContent_ReturnsQrTokenOnly() {
        User u = makeUser("TEST-QR-U1", "ZX98Y7W6AB12");
        assertThat(u.getAccountQrContent()).isEqualTo("ZX98Y7W6AB12");
    }

    @Test
    void accountQrContent_NullToken_ReturnsNull() {
        User u = makeUser("TEST-QR-U2", null);
        assertThat(u.getAccountQrContent()).isNull();
    }

    @Test
    void inspectUserForCounter_ValidQrToken_succeeds() {
        User u = makeUser("TEST-QR-U3", "MN45PQ67RS89");
        BorrowService.UserScanInfo info = borrowService.inspectUserForCounter("MN45PQ67RS89");
        assertThat(info.userCode()).isEqualTo("TEST-QR-U3");
        assertThat(info.eligible()).isTrue();
    }

    @Test
    void inspectUserForCounter_UnknownQrToken_throws() {
        assertThatThrownBy(() -> borrowService.inspectUserForCounter("UNKNOWNTOKEN12"))
                .isInstanceOf(IllegalArgumentException.class)
                .message().contains("Vui lòng quét lại mã QR người dùng");
    }

    @Test
    void inspectUserForCounter_BlankQrToken_throws() {
        assertThatThrownBy(() -> borrowService.inspectUserForCounter(""))
                .isInstanceOf(IllegalArgumentException.class)
                .message().contains("Vui lòng quét lại mã QR người dùng");
        assertThatThrownBy(() -> borrowService.inspectUserForCounter("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .message().contains("Vui lòng quét lại mã QR người dùng");
    }

    @Test
    void inspectUserForCounter_LockedUser_notEligible() {
        User u = makeUser("TEST-QR-U4", "TU23VW45XY67");
        u.setBorrowLocked(true);
        userRepository.save(u);
        BorrowService.UserScanInfo info = borrowService.inspectUserForCounter("TU23VW45XY67");
        assertThat(info.userCode()).isEqualTo("TEST-QR-U4");
        assertThat(info.eligible()).isFalse();
        assertThat(info.message()).contains("3-Strike");
    }

    @Test
    void borrowDeviceAt_EmptyUserCode_throws() {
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

        makeUser("TEST-QR-BORROW", "ZA23BC45DE67");

        assertThatThrownBy(() -> borrowService.borrowDeviceAt(
                "DEV-QR-TOKEN-TEST", "", "KHO01",
                LocalDateTime.now()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Vui lòng quét lại mã QR người dùng");
    }
}
