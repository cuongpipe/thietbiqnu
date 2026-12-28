package vn.qnu.edu.thietbiqnu.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;

/** Runs only when an explicitly named local qnu_test_* database is supplied. */
@EnabledIfSystemProperty(
        named = "qnu.test.db.url",
        matches = "jdbc:mysql://localhost:3306/qnu_test_[A-Za-z0-9_]+(?:\\?.*)?")
@SpringBootTest
@Transactional
class BorrowTicketRepositoryReportFilteringTests {

    private record SeedData(Room roomA, ShiftConfig shift, User user, Device deviceA) {
    }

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
    private BorrowTicketRepository borrowTicketRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ShiftConfigRepository shiftConfigRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private SeedData seed() {
        Category cat = categoryRepository.save(new Category("Cat Report", "FIXED"));
        Room roomA = roomRepository.save(new Room("Phòng A", "Tòa A", "Máy"));
        Room roomB = roomRepository.save(new Room("Phòng B", "Tòa B", "Máy"));
        ShiftConfig shift = shiftConfigRepository.save(new ShiftConfig("Sáng", java.time.LocalTime.of(7, 0), java.time.LocalTime.of(9, 0)));
        User user = new User();
        user.setUserCode("REPORT-U1");
        user.setFullName("Report U1");
        user.setEmail("reportu1@qnu.edu.vn");
        user.setUserType("Student");
        user.setRole(roleRepository.findByRoleName("USER").orElseThrow());
        user.setPasswordHash("hash");
        user.setMustChangePassword(false);
        user = userRepository.save(user);

        Device d1 = new Device();
        d1.setDeviceId("DEV-REP-1");
        d1.setDeviceName("Thiết bị 1");
        d1.setCategory(cat);
        d1.setRoom(roomA);
        d1 = deviceRepository.save(d1);
        Device d2 = new Device();
        d2.setDeviceId("DEV-REP-2");
        d2.setDeviceName("Thiết bị 2");
        d2.setCategory(cat);
        d2.setRoom(roomB);
        d2 = deviceRepository.save(d2);

        BorrowTicket tA1 = new BorrowTicket();
        tA1.setBorrower(user);
        tA1.setDevice(d1);
        tA1.setRoom(roomA);
        tA1.setShift(shift);
        tA1.setBorrowTime(LocalDateTime.of(2026, 1, 5, 8, 0));
        tA1.setDeadlineTime(LocalDateTime.of(2026, 1, 5, 9, 0));
        tA1.setStatus("Borrowing");
        borrowTicketRepository.save(tA1);

        BorrowTicket tA2 = new BorrowTicket();
        tA2.setBorrower(user);
        tA2.setDevice(d1);
        tA2.setRoom(roomA);
        tA2.setShift(shift);
        tA2.setBorrowTime(LocalDateTime.of(2026, 1, 10, 8, 0));
        tA2.setDeadlineTime(LocalDateTime.of(2026, 1, 10, 9, 0));
        tA2.setStatus("Borrowing");
        borrowTicketRepository.save(tA2);

        BorrowTicket tB = new BorrowTicket();
        tB.setBorrower(user);
        tB.setDevice(d2);
        tB.setRoom(roomB);
        tB.setShift(shift);
        tB.setBorrowTime(LocalDateTime.of(2026, 1, 6, 8, 0));
        tB.setDeadlineTime(LocalDateTime.of(2026, 1, 6, 9, 0));
        tB.setStatus("Borrowing");
        borrowTicketRepository.save(tB);

        return new SeedData(roomA, shift, user, d1);
    }

    @Test
    void filterByRoomAndDateRange() {
        SeedData seed = seed();
        Page<BorrowTicket> result = borrowTicketRepository.findAllWithDetailsForReport(seed.roomA().getRoomId(),
                LocalDateTime.of(2026, 1, 1, 0, 0),
                LocalDateTime.of(2026, 1, 7, 23, 59, 59), PageRequest.of(0, 50));
        assertThat(result.getContent()).extracting(BorrowTicket::getTicketId).hasSize(1);
    }

    @Test
    void noFilterReturnsAll() {
        seed();
        Page<BorrowTicket> result = borrowTicketRepository.findAllWithDetailsForReport(null, null, null, Pageable.unpaged());
        assertThat(result.getContent()).hasSize(3);
    }

    @Test
    void includesLastMicrosecondOnEndDate() {
        SeedData seed = seed();
        BorrowTicket lastMicrosecond = new BorrowTicket();
        lastMicrosecond.setBorrower(seed.user());
        lastMicrosecond.setDevice(seed.deviceA());
        lastMicrosecond.setRoom(seed.roomA());
        lastMicrosecond.setShift(seed.shift());
        lastMicrosecond.setBorrowTime(LocalDateTime.of(2026, 1, 5, 23, 59, 59, 999_999_000));
        lastMicrosecond.setDeadlineTime(LocalDateTime.of(2026, 1, 6, 1, 0));
        lastMicrosecond.setStatus("Borrowing");
        borrowTicketRepository.saveAndFlush(lastMicrosecond);

        Page<BorrowTicket> result = borrowTicketRepository.findAllWithDetailsForReport(seed.roomA().getRoomId(),
                LocalDateTime.of(2026, 1, 5, 0, 0),
                LocalDateTime.of(2026, 1, 5, 23, 59, 59, 999_999_999), PageRequest.of(0, 50));

        assertThat(result.getContent()).extracting(BorrowTicket::getTicketId).contains(lastMicrosecond.getTicketId());
    }
}
