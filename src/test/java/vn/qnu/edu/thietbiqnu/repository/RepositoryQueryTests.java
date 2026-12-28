package vn.qnu.edu.thietbiqnu.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.User;

@SpringBootTest
@Transactional
class RepositoryQueryTests {

    @Autowired
    private IncidentTicketRepository incidentTicketRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private RoleRepository roleRepository;

    private User makeUser(String code, String roleName) {
        User u = new User();
        u.setUserCode(code);
        u.setFullName("Test " + code);
        u.setEmail(code + "@qnu.edu.vn");
        u.setUserType("Student");
        u.setRole(roleRepository.findByRoleName(roleName).orElseThrow());
        u.setPasswordHash("hash");
        u.setMustChangePassword(false);
        return userRepository.save(u);
    }

    private Device makeDevice(String id, String status, String groupType) {
        Category cat = categoryRepository.findAll().stream()
                .filter(c -> groupType.equals(c.getGroupType()))
                .findFirst().orElseGet(() -> {
                    Category c = new Category();
                    c.setCategoryName("Test Cat " + groupType);
                    c.setGroupType(groupType);
                    return categoryRepository.save(c);
                });
        Room room = roomRepository.findAll().stream().findFirst().orElseGet(() -> {
            Room r = new Room();
            r.setRoomName("T-TEST");
            return roomRepository.save(r);
        });
        Device d = new Device();
        d.setDeviceId(id);
        d.setDeviceName("Thiết bị test " + id);
        d.setStatus(status);
        d.setCategory(cat);
        d.setRoom(room);
        return deviceRepository.save(d);
    }

    // ---------- IncidentTicketRepository ----------

    @Test
    void existsPendingOrProcessingByDeviceId() {
        Device d = makeDevice("DEV-TEST-INC1", "Ready", "FIXED");
        User u = makeUser("TEST-INC-U1", "USER");

        IncidentTicket t = new IncidentTicket();
        t.setReporter(u);
        t.setDevice(d);
        t.setDescription("Mô tả lỗi test đủ dài hơn 10 ky tu");
        t.setImagePath("/uploads/test.jpg");
        t.setStatus("Pending");
        incidentTicketRepository.save(t);

        assertThat(incidentTicketRepository.existsPendingOrProcessingByDeviceId(d.getDeviceId())).isTrue();
        assertThat(incidentTicketRepository.existsPendingOrProcessingByDeviceId("DEV-NONEXISTENT")).isFalse();
    }

    @Test
    void existsOtherPendingOrProcessingByDeviceId() {
        Device d = makeDevice("DEV-TEST-INC2", "Ready", "FIXED");
        User u = makeUser("TEST-INC-U2", "USER");

        IncidentTicket t1 = new IncidentTicket();
        t1.setReporter(u);
        t1.setDevice(d);
        t1.setDescription("Mô tả lỗi test đầu tiên đủ dài");
        t1.setImagePath("/uploads/test1.jpg");
        t1.setStatus("Pending");
        IncidentTicket saved = incidentTicketRepository.save(t1);

        assertThat(incidentTicketRepository.existsOtherPendingOrProcessingByDeviceId(saved.getIncidentId(), d.getDeviceId())).isFalse();

        IncidentTicket t2 = new IncidentTicket();
        t2.setReporter(u);
        t2.setDevice(d);
        t2.setDescription("Mô tả lỗi test thứ hai đủ dài ky tu");
        t2.setImagePath("/uploads/test2.jpg");
        t2.setStatus("Processing");
        incidentTicketRepository.save(t2);

        assertThat(incidentTicketRepository.existsOtherPendingOrProcessingByDeviceId(saved.getIncidentId(), d.getDeviceId())).isTrue();
    }

    // ---------- DeviceRepository ----------

    @Test
    void findAllWithDetails_filterByRoomGroupTypeStatus() {
        makeDevice("DEV-TEST-D1", "Ready", "FIXED");
        makeDevice("DEV-TEST-D2", "InUse", "ROTATING");

        Room room = roomRepository.findAll().stream().findFirst().orElseThrow();

        List<Device> byFixedReady = deviceRepository.findAllWithDetails(room.getRoomId(), "FIXED", "Ready");
        assertThat(byFixedReady).anyMatch(d -> "DEV-TEST-D1".equals(d.getDeviceId()));

        List<Device> byRotating = deviceRepository.findAllWithDetails(null, "ROTATING", null);
        assertThat(byRotating).anyMatch(d -> "DEV-TEST-D2".equals(d.getDeviceId()));

        List<Device> all = deviceRepository.findAllWithDetails(null, null, null);
        assertThat(all).extracting(Device::getDeviceId).contains("DEV-TEST-D1", "DEV-TEST-D2");
    }

    @Test
    void findByIdsWithDetails() {
        makeDevice("DEV-TEST-ID1", "Ready", "FIXED");
        makeDevice("DEV-TEST-ID2", "Ready", "FIXED");

        List<Device> found = deviceRepository.findByIdsWithDetails(List.of("DEV-TEST-ID1", "DEV-TEST-ID2"));
        assertThat(found).hasSize(2);
        assertThat(found).extracting(Device::getDeviceId).containsExactlyInAnyOrder("DEV-TEST-ID1", "DEV-TEST-ID2");

        List<Device> partial = deviceRepository.findByIdsWithDetails(List.of("DEV-TEST-ID1"));
        assertThat(partial).hasSize(1);
    }

    // ---------- UserRepository ----------

    @Test
    void searchUsers_byKeywordAndRole() {
        makeUser("TEST-SEARCH-U1", "USER");
        makeUser("TEST-SEARCH-U2", "ADMIN");

        List<User> byKw = userRepository.searchUsers("SEARCH-U1", null);
        assertThat(byKw).anyMatch(u -> "TEST-SEARCH-U1".equals(u.getUserCode()));

        List<User> byRole = userRepository.searchUsers(null, "ADMIN");
        assertThat(byRole).anyMatch(u -> "TEST-SEARCH-U2".equals(u.getUserCode()));

        List<User> byBoth = userRepository.searchUsers("SEARCH-U2", "ADMIN");
        assertThat(byBoth).anyMatch(u -> "TEST-SEARCH-U2".equals(u.getUserCode()));
    }

    @Test
    void findPenaltyAccountsByKeyword() {
        User locked = makeUser("TEST-PENALTY-U1", "USER");
        locked.setPenaltyCount(2);
        locked.setBorrowLocked(true);
        userRepository.save(locked);

        makeUser("TEST-PENALTY-U2", "USER");

        List<User> penalties = userRepository.findPenaltyAccountsByKeyword(null);
        assertThat(penalties).anyMatch(u -> "TEST-PENALTY-U1".equals(u.getUserCode()));

        List<User> byKw = userRepository.findPenaltyAccountsByKeyword("PENALTY-U1");
        assertThat(byKw).anyMatch(u -> "TEST-PENALTY-U1".equals(u.getUserCode()));
    }

    // ---------- AuditLogRepository ----------

    @Test
    void searchWithFilters_byKeywordAndDateRange() {
        User u = makeUser("TEST-AUDIT-U1", "USER");

        auditLogRepository.save(new AuditLog(u, "BAO_HONG", "Báo hỏng thiết bị DEV-TEST-A"));
        auditLogRepository.save(new AuditLog(u, "CAP_PHAT", "Cấp phát thiết bị DEV-TEST-B"));
        auditLogRepository.save(new AuditLog(u, "THU_HOI", "Thu hồi thiết bị DEV-TEST-C"));

        LocalDateTime now = LocalDateTime.now();

        Page<AuditLog> byKw = auditLogRepository.searchWithFilters("BAO_HONG", null, null, Pageable.unpaged());
        assertThat(byKw.getContent()).anyMatch(a -> "BAO_HONG".equals(a.getAction()));

        Page<AuditLog> byDate = auditLogRepository.searchWithFilters(null, now.minusDays(1), now.plusDays(1), Pageable.unpaged());
        assertThat(byDate.getContent()).extracting(AuditLog::getAction).contains("BAO_HONG", "CAP_PHAT", "THU_HOI");

        Page<AuditLog> byKwAndDate = auditLogRepository.searchWithFilters("CAP_PHAT", now.minusDays(1), now.plusDays(1), Pageable.unpaged());
        assertThat(byKwAndDate.getContent()).anyMatch(a -> "CAP_PHAT".equals(a.getAction()));

        // null kw and null dates (khóa lỗi LocalDate/LocalDateTime trước đó)
        Page<AuditLog> all = auditLogRepository.searchWithFilters(null, null, null, Pageable.unpaged());
        assertThat(all.getContent()).extracting(AuditLog::getAction).contains("BAO_HONG", "CAP_PHAT", "THU_HOI");
    }
}
