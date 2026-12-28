package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Integration test cho ImageRetentionService.cleanOldImages(). Chỉ chạy khi cung cấp
 * sistem property qnu.test.db.url trỏ tới CSDB qnu_test_* cô lập, không phải thietbiqnu.
 */
@EnabledIfSystemProperty(
        named = "qnu.test.db.url",
        matches = "jdbc:mysql://localhost:3306/qnu_test_[A-Za-z0-9_]+(?:\\?.*)?")
@SpringBootTest
@Transactional
class ImageRetentionServiceIntegrationTests {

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

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Autowired
    private ImageRetentionService imageRetentionService;

    @Autowired
    private IncidentTicketRepository incidentTicketRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ShiftConfigRepository shiftConfigRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private Path writeFile(String filename, byte[] content) throws Exception {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);
        Path target = uploadPath.resolve(filename);
        Files.write(target, content);
        return target;
    }

    private Object[] seedOldAndCurrent() throws Exception {
        Category cat = categoryRepository.save(new Category("Cat Ret", "FIXED"));
        Room room = roomRepository.save(new Room("Phòng Ret", "Tòa Ret", "Máy"));
        ShiftConfig shift = shiftConfigRepository.save(new ShiftConfig("Sáng", java.time.LocalTime.of(7, 0), java.time.LocalTime.of(9, 0)));
        User user = new User();
        user.setUserCode("RET-U1");
        user.setFullName("Ret U1");
        user.setEmail("retu1@qnu.edu.vn");
        user.setUserType("Student");
        user.setRole(roleRepository.findByRoleName("USER").orElseThrow());
        user.setPasswordHash("hash");
        user.setMustChangePassword(false);
        user = userRepository.save(user);

        Device device = new Device();
        device.setDeviceId("DEV-RET-1");
        device.setDeviceName("Thiết bị Ret");
        device.setCategory(cat);
        device.setRoom(room);
        device = deviceRepository.save(device);

        // Ảnh cũ hơn 12 tháng: Resolved + resolvedTime cũ
        IncidentTicket oldTicket = new IncidentTicket();
        oldTicket.setReporter(user);
        oldTicket.setDevice(device);
        oldTicket.setDescription("Mô tả lỗi cũ đủ dài hơn 10 ky tu.");
        oldTicket.setImagePath("/uploads/" + UUID.randomUUID() + ".jpg");
        oldTicket.setReportTime(LocalDateTime.of(2024, 1, 1, 8, 0));
        oldTicket.setStatus("Resolved");
        oldTicket.setResolvedTime(LocalDateTime.of(2024, 1, 2, 8, 0));
        oldTicket.setResolvedImagePath("/uploads/" + UUID.randomUUID() + ".png");
        oldTicket = incidentTicketRepository.save(oldTicket);

        // Tạo file ảnh cũ trên đĩa
        String oldImgFile = oldTicket.getImagePath().replace("/uploads/", "");
        String oldResFile = oldTicket.getResolvedImagePath().replace("/uploads/", "");
        writeFile(oldImgFile, new byte[]{1, 2, 3});
        writeFile(oldResFile, new byte[]{4, 5, 6});

        // Ảnh hiện hành: Resolved + resolvedTime gần đây
        IncidentTicket currentTicket = new IncidentTicket();
        currentTicket.setReporter(user);
        currentTicket.setDevice(device);
        currentTicket.setDescription("Mô tả lỗi hiện hành đủ dài hơn 10 ky tu.");
        currentTicket.setImagePath("/uploads/" + UUID.randomUUID() + ".jpg");
        currentTicket.setReportTime(LocalDateTime.now());
        currentTicket.setStatus("Resolved");
        currentTicket.setResolvedTime(LocalDateTime.now());
        currentTicket.setResolvedImagePath("/uploads/" + UUID.randomUUID() + ".png");
        currentTicket = incidentTicketRepository.save(currentTicket);

        String curImgFile = currentTicket.getImagePath().replace("/uploads/", "");
        String curResFile = currentTicket.getResolvedImagePath().replace("/uploads/", "");
        writeFile(curImgFile, new byte[]{7, 8, 9});
        writeFile(curResFile, new byte[]{10, 11, 12});

        return new Object[]{oldTicket, currentTicket};
    }

    @Test
    void xoaAnhCuDatPathNull() throws Exception {
        Object[] seed = seedOldAndCurrent();
        IncidentTicket oldTicket = (IncidentTicket) seed[0];
        IncidentTicket currentTicket = (IncidentTicket) seed[1];

        String oldImgFile = oldTicket.getImagePath().replace("/uploads/", "");
        String oldResFile = oldTicket.getResolvedImagePath().replace("/uploads/", "");
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();

        ImageRetentionService.CleanResult result = imageRetentionService.cleanOldImages();

        assertThat(result.deleted()).isGreaterThanOrEqualTo(2);
        assertThat(result.errors()).isZero();

        IncidentTicket oldAfter = incidentTicketRepository.findById(oldTicket.getIncidentId()).orElseThrow();
        assertThat(oldAfter.getImagePath()).isNull();
        assertThat(oldAfter.getResolvedImagePath()).isNull();
        assertThat(Files.notExists(uploadPath.resolve(oldImgFile))).isTrue();
        assertThat(Files.notExists(uploadPath.resolve(oldResFile))).isTrue();

        // Ảnh hiện hành giữ nguyên
        IncidentTicket currentAfter = incidentTicketRepository.findById(currentTicket.getIncidentId()).orElseThrow();
        assertThat(currentAfter.getImagePath()).isNotNull();
        assertThat(currentAfter.getResolvedImagePath()).isNotNull();
    }

    @Test
    void duongBiDuongKeoDuocGanLaiLoiGiuNguyenDuong() throws Exception {
        Object[] seed = seedOldAndCurrent();
        IncidentTicket oldTicket = (IncidentTicket) seed[0];

        // Thiết lập imagePath bị path traversal -> deleteFile tra ve ERROR, duong duoc giu nguyen
        IncidentTicket toUpdate = incidentTicketRepository.findById(oldTicket.getIncidentId()).orElseThrow();
        toUpdate.setImagePath("/uploads/../../../secret.txt");
        incidentTicketRepository.saveAndFlush(toUpdate);

        ImageRetentionService.CleanResult result = imageRetentionService.cleanOldImages();

        assertThat(result.errors()).isGreaterThanOrEqualTo(1);
        IncidentTicket after = incidentTicketRepository.findById(oldTicket.getIncidentId()).orElseThrow();
        assertThat(after.getImagePath()).isEqualTo("/uploads/../../../secret.txt");
    }
}
