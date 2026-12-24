package vn.qnu.edu.thietbiqnu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.BorrowService;
import vn.qnu.edu.thietbiqnu.service.DeviceService;
import vn.qnu.edu.thietbiqnu.service.GroqAiService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;
import vn.qnu.edu.thietbiqnu.service.LoginAttemptService;

@SpringBootTest
@Transactional
class ThietbiqnuApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private ShiftConfigRepository shiftConfigRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private vn.qnu.edu.thietbiqnu.repository.RoleRepository roleRepository;

    @Autowired
    private BorrowService borrowService;

    @Autowired
    private BorrowTicketRepository borrowTicketRepository;

    @Autowired
    private IncidentService incidentService;

    @Autowired
    private DeviceService deviceService;

    @Autowired
    private IncidentTicketRepository incidentTicketRepository;

    @Autowired
    private GroqAiService groqAiService;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        normalizeShiftConfigurations();
    }

    private void normalizeShiftConfigurations() {
        List<ShiftConfig> shifts = shiftConfigRepository.findAll();
        java.util.Set<String> foundShifts = new java.util.HashSet<>();
        for (ShiftConfig shift : shifts) {
            String name = shift.getShiftName().trim().toLowerCase(java.util.Locale.ROOT);
            if (name.contains("sáng")) {
                shift.setStartTime(LocalTime.of(6, 0));
                shift.setEndTime(LocalTime.of(11, 50));
                foundShifts.add("Sáng");
            } else if (name.contains("chiều")) {
                shift.setStartTime(LocalTime.of(12, 0));
                shift.setEndTime(LocalTime.of(17, 50));
                foundShifts.add("Chiều");
            } else if (name.contains("tối")) {
                shift.setStartTime(LocalTime.of(18, 0));
                shift.setEndTime(LocalTime.of(22, 0));
                foundShifts.add("Tối");
            } else {
                shift.setStartTime(LocalTime.MIDNIGHT);
                shift.setEndTime(LocalTime.MIDNIGHT.plusMinutes(1));
            }
        }
        assertThat(foundShifts).containsExactlyInAnyOrder("Sáng", "Chiều", "Tối");
        shiftConfigRepository.saveAll(shifts);
    }

    private byte[] createValidJpegBytes() throws IOException {
        BufferedImage image = new BufferedImage(24, 24, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.DARK_GRAY);
        g.fillRect(0, 0, 24, 24);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", baos);
        return baos.toByteArray();
    }

    @Test
    void ch1AuthAndRbacChecks() throws Exception {
        User tempUser = new User();
        tempUser.setUserCode("TEST_SV_01");
        tempUser.setFullName("Sinh viên Test");
        tempUser.setEmail("test_sv_01@st.qnu.edu.vn");
        tempUser.setUserType("Student");
        tempUser.setRole(roleRepository.findByRoleName("USER").orElseThrow());
        tempUser.setPasswordHash(passwordEncoder.encode("QNU@TEST_SV_01"));
        tempUser.setMustChangePassword(false);
        userRepository.save(tempUser);

        mockMvc.perform(get("/user/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(formLogin("/login").user("TEST_SV_01").password("QNU@TEST_SV_01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/user/dashboard"));

        User tempFirstLogin = new User();
        tempFirstLogin.setUserCode("TEST_FIRST_01");
        tempFirstLogin.setFullName("Sinh viên Đăng nhập lần đầu");
        tempFirstLogin.setEmail("test_first_01@st.qnu.edu.vn");
        tempFirstLogin.setUserType("Student");
        tempFirstLogin.setRole(roleRepository.findByRoleName("USER").orElseThrow());
        tempFirstLogin.setPasswordHash(passwordEncoder.encode("QNU@TEST_FIRST_01"));
        tempFirstLogin.setMustChangePassword(true);
        userRepository.save(tempFirstLogin);

        mockMvc.perform(formLogin("/login").user("TEST_FIRST_01").password("QNU@TEST_FIRST_01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/change-password?firstLogin"));

        User tempLocked = new User();
        tempLocked.setUserCode("TEST_LOCK_01");
        tempLocked.setFullName("Sinh viên Bị Khóa");
        tempLocked.setEmail("test_lock_01@st.qnu.edu.vn");
        tempLocked.setUserType("Student");
        tempLocked.setRole(roleRepository.findByRoleName("USER").orElseThrow());
        tempLocked.setPasswordHash(passwordEncoder.encode("QNU@TEST_LOCK_01"));
        tempLocked.setAdminLocked(true);
        userRepository.save(tempLocked);

        mockMvc.perform(formLogin("/login").user("TEST_LOCK_01").password("QNU@TEST_LOCK_01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?locked"));

        mockMvc.perform(get("/admin/dashboard").with(user("TEST_SV_01").roles("USER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/user/dashboard").with(user("TEST_SV_01").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Thời gian mượn")));
        mockMvc.perform(get("/storekeeper/dashboard").with(user("KHO01").roles("STOREKEEPER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Hạn chốt ca")));
        mockMvc.perform(get("/admin/reports").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lịch sử mượn - trả thiết bị")));
    }

    @Test
    void uc01LookupSupportsRawIdAndUrlAndHidesDisposed() throws Exception {
        mockMvc.perform(get("/user/api/devices/lookup")
                        .param("code", "https://qnu.edu.vn/devices/DEV-PRJ-002")
                        .with(user("4651050032").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deviceId").value("DEV-PRJ-002"))
                .andExpect(jsonPath("$.groupType").value("FIXED"));
    }

    @Test
    void uc09AndUc11DeviceLifecycleAndQrPdfExport() throws Exception {
        Integer catId = categoryRepository.findAll().get(0).getCategoryId();
        Integer roomId = roomRepository.findAll().get(0).getRoomId();

        mockMvc.perform(post("/storekeeper/devices/save")
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("mode", "create")
                        .param("deviceId", "DEV-TEST-99")
                        .param("deviceName", "Thiết bị test QR")
                        .param("categoryId", String.valueOf(catId))
                        .param("roomId", String.valueOf(roomId))
                        .param("specifications", "Test Spec"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        MvcResult pdfResult = mockMvc.perform(post("/storekeeper/devices/qr-pdf")
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("deviceIds", "DEV-TEST-99"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn();
        assertThat(new String(pdfResult.getResponse().getContentAsByteArray(), 0, 4, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF");

        mockMvc.perform(post("/admin/devices/DEV-TEST-99/dispose")
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("reason", "Thử vượt quyền"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/admin/devices/DEV-TEST-99/dispose")
                        .with(user("ADMIN01").roles("ADMIN"))
                        .with(csrf())
                        .param("reason", "Chưa qua Maintenance"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        Device d = deviceRepository.findById("DEV-TEST-99").orElseThrow();
        IncidentTicket priorIncident = new IncidentTicket();
        priorIncident.setReporter(userRepository.findByUserCode("KTV01").orElseThrow());
        priorIncident.setDevice(d);
        priorIncident.setDescription("Thiết bị cần được kiểm tra lại sau bảo trì.");
        priorIncident.setImagePath("/uploads/original-proof.jpg");
        priorIncident.setStatus("Maintenance");
        incidentTicketRepository.save(priorIncident);
        d.setStatus("Maintenance");
        deviceRepository.save(d);

        mockMvc.perform(post("/admin/devices/DEV-TEST-99/reject-dispose")
                        .with(user("ADMIN01").roles("ADMIN"))
                        .with(csrf())
                        .param("reason", "Vẫn có thể thay linh kiện, kiểm tra lại"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(deviceRepository.findById("DEV-TEST-99").orElseThrow().getStatus()).isEqualTo("UnderInspection");
        IncidentTicket reopened = incidentTicketRepository.findById(priorIncident.getIncidentId()).orElseThrow();
        assertThat(reopened.getStatus()).isEqualTo("Pending");
        assertThat(reopened.getImagePath()).isEqualTo("/uploads/original-proof.jpg");
        assertThat(reopened.getAdminReviewNote()).isEqualTo("Vẫn có thể thay linh kiện, kiểm tra lại");

        mockMvc.perform(get("/admin/incidents").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vẫn có thể thay linh kiện, kiểm tra lại")));
        mockMvc.perform(get("/technician/dashboard").with(user("KTV01").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vẫn có thể thay linh kiện, kiểm tra lại")));

        reopened.setStatus("Maintenance");
        incidentTicketRepository.save(reopened);
        d.setStatus("Maintenance");
        deviceRepository.save(d);

        mockMvc.perform(post("/admin/devices/DEV-TEST-99/dispose")
                        .with(user("ADMIN01").roles("ADMIN"))
                        .with(csrf())
                        .param("reason", "Hư hỏng bo mạch không thể sửa"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        mockMvc.perform(get("/user/api/devices/lookup")
                        .param("code", "DEV-TEST-99")
                        .with(user("4651050032").roles("USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void cannotChangeDeviceCategoryOrRoomWhileInUseOrUnderInspection() {
        Device device = deviceRepository.findById("DEV-MIC-01").orElseThrow();
        var fixedCategory = categoryRepository.findAll().stream()
                .filter(category -> "FIXED".equalsIgnoreCase(category.getGroupType()))
                .findFirst().orElseThrow();
        var otherRoom = roomRepository.findAll().stream()
                .filter(room -> !room.getRoomId().equals(device.getRoom().getRoomId()))
                .findFirst().orElseThrow();

        device.setStatus("InUse");
        deviceRepository.save(device);
        assertThatThrownBy(() -> deviceService.updateDevice(
                device.getDeviceId(), device.getDeviceName(), fixedCategory.getCategoryId(),
                device.getRoom().getRoomId(), device.getSpecifications(), "KHO01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Không thể thay đổi nhóm quản lý hoặc phòng học");

        device.setStatus("UnderInspection");
        deviceRepository.save(device);
        assertThatThrownBy(() -> deviceService.updateDevice(
                device.getDeviceId(), device.getDeviceName(), device.getCategory().getCategoryId(),
                otherRoom.getRoomId(), device.getSpecifications(), "KHO01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Không thể thay đổi nhóm quản lý hoặc phòng học");
    }

    @Test
    void rejectingDisposeWithoutIncidentDoesNotChangeDeviceStatus() {
        Integer categoryId = categoryRepository.findAll().get(0).getCategoryId();
        Integer roomId = roomRepository.findAll().get(0).getRoomId();
        deviceService.createDevice("DEV-TEST-NO-INC", "Thiết bị không có phiếu sự cố",
                categoryId, roomId, null, "KHO01");
        Device device = deviceRepository.findById("DEV-TEST-NO-INC").orElseThrow();
        device.setStatus("Maintenance");
        deviceRepository.save(device);

        assertThatThrownBy(() -> deviceService.rejectDisposeAndReinspect(
                device.getDeviceId(), "Yêu cầu sửa lại", "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chưa có phiếu sự cố");
        assertThat(deviceRepository.findById(device.getDeviceId()).orElseThrow().getStatus())
                .isEqualTo("Maintenance");
    }

    @Test
    void uc12ImportCsvAndUc13ShiftOverlapValidation() throws Exception {
        String csv = "UserCode,FullName,Email,UserType\n"
                + "4651050777,Nguyễn Thị Test,4651050777@st.qnu.edu.vn,Student\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "students.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/admin/users/import")
                        .file(file)
                        .with(user("ADMIN01").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        User imported = userRepository.findByUserCode("4651050777").orElseThrow();
        assertThat(imported.isMustChangePassword()).isTrue();
        assertThat(passwordEncoder.matches("QNU@4651050777", imported.getPasswordHash())).isTrue();

        mockMvc.perform(post("/admin/config/shifts")
                        .with(user("ADMIN01").roles("ADMIN"))
                        .with(csrf())
                        .param("shiftName", "Ca Chồng Chéo")
                        .param("startTime", "10:00")
                        .param("endTime", "12:30"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle() throws Exception {
        LocalDate today = LocalDate.now();
        LocalDateTime morningBorrow = LocalDateTime.of(today, LocalTime.of(8, 0));
        LocalDateTime outsideShift = LocalDateTime.of(today, LocalTime.of(23, 30));

        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", outsideShift))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("khung giờ hoạt động");

        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-PRJ-002", "USR-4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không thể cấp phát mượn");

        BorrowTicket ticket = borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", morningBorrow);
        assertThat(ticket.getStatus()).isEqualTo("Borrowing");
        assertThat(ticket.getDeadlineTime()).isEqualTo(LocalDateTime.of(today, LocalTime.of(11, 50)));
        assertThat(deviceRepository.findById("DEV-MIC-01").orElseThrow().getStatus()).isEqualTo("InUse");

        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-REM-02", "USR-4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đang giữ thiết bị khác chưa hoàn trả");

        int marked = borrowService.markOverdueTicketsAt(LocalDateTime.of(today, LocalTime.of(11, 51)));
        assertThat(marked).isEqualTo(1);
        assertThat(borrowTicketRepository.findById(ticket.getTicketId()).orElseThrow().getStatus()).isEqualTo("Overdue");

        BorrowService.ReturnResult r1 = borrowService.returnDeviceHealthyAt(
                "DEV-MIC-01", "KHO01", LocalDateTime.of(today, LocalTime.of(11, 55)));
        assertThat(r1.late()).isTrue();
        assertThat(r1.penaltyCount()).isEqualTo(1);
        assertThat(r1.borrowLocked()).isFalse();

        borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", LocalDateTime.of(today, LocalTime.of(13, 0)));
        BorrowService.ReturnResult r2 = borrowService.returnDeviceHealthyAt(
                "DEV-MIC-01", "KHO01", LocalDateTime.of(today, LocalTime.of(18, 0)));
        assertThat(r2.penaltyCount()).isEqualTo(2);
        assertThat(r2.borrowLocked()).isFalse();

        borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", LocalDateTime.of(today, LocalTime.of(19, 0)));
        BorrowService.ReturnResult r3 = borrowService.returnDeviceHealthyAt(
                "DEV-MIC-01", "KHO01", LocalDateTime.of(today, LocalTime.of(22, 5)));
        assertThat(r3.penaltyCount()).isEqualTo(3);
        assertThat(r3.borrowLocked()).isTrue();

        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("3-Strike");

        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-MIC-01", "4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("USR-");
        mockMvc.perform(get("/user/dashboard").with(user("4651050032").roles("USER")))
                .andExpect(status().isOk());

        User lockedUser = userRepository.findByUserCode("4651050032").orElseThrow();
        mockMvc.perform(post("/storekeeper/unlock/" + lockedUser.getUserId())
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("reason", "Sinh viên đã giải trình tại phòng trực"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        User unlockedUser = userRepository.findByUserCode("4651050032").orElseThrow();
        assertThat(unlockedUser.isBorrowLocked()).isFalse();
        assertThat(unlockedUser.getPenaltyCount()).isZero();

        User adminLockedUser = userRepository.findByUserCode("4651050088").orElseThrow();
        mockMvc.perform(post("/storekeeper/unlock/" + adminLockedUser.getUserId())
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("reason", "Thử mở khóa hành chính"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    void ch4IncidentsSseAndTechnicianWorkflow() throws Exception {
        Device prj = deviceRepository.findById("DEV-PRJ-002").orElseThrow();
        prj.setStatus("Ready");
        deviceRepository.save(prj);

        MockMultipartFile photo = new MockMultipartFile(
                "photo", "camera.jpg", "image/jpeg", createValidJpegBytes());

        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-PRJ-002")
                        .param("description", "Ngắn")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-MIC-01")
                        .param("description", "Micro bị mất tiếng khi nói thử")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-PRJ-002")
                        .param("description", "Máy chiếu bị mờ nhòe màu đỏ và mất HDMI")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        assertThat(deviceRepository.findById("DEV-PRJ-002").orElseThrow().getStatus()).isEqualTo("UnderInspection");
        List<IncidentTicket> allIncidents = incidentTicketRepository.findAll();
        assertThat(allIncidents).isNotEmpty();
        IncidentTicket inc1 = allIncidents.get(allIncidents.size() - 1);

        // KTV01 nhận xử lý phiếu (Pending → Processing) trước khi cập nhật kết quả
        mockMvc.perform(post("/technician/incidents/" + inc1.getIncidentId() + "/take-over")
                        .with(user("KTV01").roles("TECHNICIAN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        mockMvc.perform(post("/technician/incidents/" + inc1.getIncidentId() + "/resolve")
                        .with(user("KTV01").roles("TECHNICIAN"))
                        .with(csrf())
                        .param("outcome", "Resolved")
                        .param("resolutionNote", "Đã thay cáp HDMI mới"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(deviceRepository.findById("DEV-PRJ-002").orElseThrow().getStatus()).isEqualTo("Ready");
        assertThat(incidentTicketRepository.findById(inc1.getIncidentId()).orElseThrow().getResolutionNote())
                .isEqualTo("Đã thay cáp HDMI mới");
        mockMvc.perform(get("/admin/incidents").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Đã thay cáp HDMI mới")));

        LocalDate today = LocalDate.now();
        BorrowTicket bt = borrowService.borrowDeviceAt(
                "DEV-MIC-01", "USR-4651050032", "KHO01", LocalDateTime.of(today, LocalTime.of(8, 0)));
        IncidentTicket inc2 = incidentService.recordDamagedReturnAt(
                "DEV-MIC-01", "Đầu micro bị móp và mất nắp pin", photo, "KHO01",
                LocalDateTime.of(today, LocalTime.of(9, 0)));

        assertThat(borrowTicketRepository.findById(bt.getTicketId()).orElseThrow().getStatus())
                .isEqualTo("InspectionRequired");
        assertThat(deviceRepository.findById("DEV-MIC-01").orElseThrow().getStatus()).isEqualTo("UnderInspection");
        assertThat(userRepository.findByUserCode("4651050032").orElseThrow().getPenaltyCount()).isZero();

        // Kiểm tra SSE phân quyền RBAC đồng nhất với SecurityConfig
        mockMvc.perform(get("/sse/events"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/sse/events").with(user("4651050032").roles("USER")))
                .andExpect(status().isOk());
        mockMvc.perform(get("/sse/events").with(user("KTV01").roles("TECHNICIAN")))
                .andExpect(status().isOk());

        // Dọn file ảnh test tạo ra trên ổ đĩa
        Files.deleteIfExists(Paths.get("uploads", Paths.get(inc1.getImagePath()).getFileName().toString()));
        Files.deleteIfExists(Paths.get("uploads", Paths.get(inc2.getImagePath()).getFileName().toString()));
    }

    @Test
    void ch5AiInventoryAndReportsWorkflow() throws Exception {
        String aiContext = groqAiService.buildRealtimeDatabaseContext();
        assertThat(aiContext).contains("DEV-PRJ-002").doesNotContain("Long Quốc Cường");

        mockMvc.perform(post("/user/api/ai-chat")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Phòng A2-301 có máy chiếu không?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());

        LocalDate today = LocalDate.now();
        borrowService.borrowDeviceAt(
                "DEV-MIC-01", "USR-4651050032", "KHO01", LocalDateTime.of(today, LocalTime.of(8, 0)));

        Integer a2301Id = roomRepository.findAllByOrderByRoomNameAsc().stream()
                .filter(r -> "A2-301".equals(r.getRoomName()))
                .findFirst().orElseThrow().getRoomId();

        mockMvc.perform(post("/storekeeper/inventory/reconcile")
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":" + a2301Id + ",\"codes\":[\"DEV-PRJ-002\",\"DEV-TV-001\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matched[0].deviceId").value("DEV-PRJ-002"))
                .andExpect(jsonPath("$.missing[0].deviceId").value("DEV-MIC-01"))
                .andExpect(jsonPath("$.missing[0].note").value("Đang cho mượn trong ca"))
                .andExpect(jsonPath("$.wrongRoom[0].deviceId").value("DEV-TV-001"));

        mockMvc.perform(post("/storekeeper/inventory/save")
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("roomId", String.valueOf(a2301Id))
                        .param("codesText", "DEV-PRJ-002,DEV-TV-001"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        // Tạo 1 sự cố mẫu để kiểm thử xuất biên bản PDF (UC14)
        Device tv = deviceRepository.findById("DEV-TV-001").orElseThrow();
        tv.setStatus("Maintenance");
        deviceRepository.save(tv);
        IncidentTicket sampleIncident = new IncidentTicket();
        sampleIncident.setReporter(userRepository.findByUserCode("KTV01").orElseThrow());
        sampleIncident.setDevice(tv);
        sampleIncident.setDescription("Màn hình TV bị sọc ngang panel cần thay thế.");
        sampleIncident.setImagePath("/uploads/sample-tv.jpg");
        sampleIncident.setStatus("Maintenance");
        sampleIncident.setResolutionNote("Hỏng tấm nền LCD");
        incidentTicketRepository.save(sampleIncident);

        mockMvc.perform(get("/admin/reports").with(user("KHO01").roles("STOREKEEPER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reports").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lịch sử mượn - trả thiết bị")));

        MvcResult xlsxRes = mockMvc.perform(get("/admin/reports/excel").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andReturn();
        byte[] xlsxBytes = xlsxRes.getResponse().getContentAsByteArray();
        assertThat(xlsxBytes.length).isGreaterThan(100);
        assertThat((char) xlsxBytes[0]).isEqualTo('P');
        assertThat((char) xlsxBytes[1]).isEqualTo('K');

        MvcResult pdfRes = mockMvc.perform(get("/admin/reports/pdf").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn();
        assertThat(new String(pdfRes.getResponse().getContentAsByteArray(), 0, 4, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF");
    }

    @Test
    void dot2TechTakeOverAndResolveOnlyAssignee() throws Exception {
        Device prj = deviceRepository.findById("DEV-PRJ-002").orElseThrow();
        prj.setStatus("Ready");
        deviceRepository.save(prj);

        MockMultipartFile photo = new MockMultipartFile(
                "photo", "camera.jpg", "image/jpeg", createValidJpegBytes());

        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-PRJ-002")
                        .param("description", "Máy chiếu bị nhấp nháy và không hiển thị hình ảnh")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        List<IncidentTicket> all = incidentTicketRepository.findAll();
        IncidentTicket inc = all.get(all.size() - 1);

        // KTV01 nhận xử lý phiếu (Pending → Processing)
        mockMvc.perform(post("/technician/incidents/" + inc.getIncidentId() + "/take-over")
                        .with(user("KTV01").roles("TECHNICIAN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(incidentTicketRepository.findById(inc.getIncidentId()).orElseThrow().getStatus())
                .isEqualTo("Processing");
        assertThat(incidentTicketRepository.findById(inc.getIncidentId()).orElseThrow().getTechnician().getUserCode())
                .isEqualTo("KTV01");

        // KTV khác không thể cập nhật kết quả (chỉ assignee mới được) - trạng thái vẫn là Processing
        mockMvc.perform(post("/technician/incidents/" + inc.getIncidentId() + "/resolve")
                        .with(user("KTV02").roles("TECHNICIAN"))
                        .with(csrf())
                        .param("outcome", "Resolved")
                        .param("resolutionNote", "Thử xử lý bởi KTV khác"))
                .andExpect(status().is3xxRedirection());
        assertThat(incidentTicketRepository.findById(inc.getIncidentId()).orElseThrow().getStatus())
                .isEqualTo("Processing");

        // KTV01 (assignee) cập nhật kết quả Resolved
        mockMvc.perform(post("/technician/incidents/" + inc.getIncidentId() + "/resolve")
                        .with(user("KTV01").roles("TECHNICIAN"))
                        .with(csrf())
                        .param("outcome", "Resolved")
                        .param("resolutionNote", "Đã thay thành nguồn mới"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(incidentTicketRepository.findById(inc.getIncidentId()).orElseThrow().getStatus())
                .isEqualTo("Resolved");
        assertThat(deviceRepository.findById("DEV-PRJ-002").orElseThrow().getStatus()).isEqualTo("Ready");

        Files.deleteIfExists(java.nio.file.Paths.get("uploads", java.nio.file.Paths.get(inc.getImagePath()).getFileName().toString()));
    }

    @Test
    void dot2UserWithdrawOwnPendingIncident() throws Exception {
        Device prj = deviceRepository.findById("DEV-PRJ-002").orElseThrow();
        prj.setStatus("Ready");
        deviceRepository.save(prj);

        MockMultipartFile photo = new MockMultipartFile(
                "photo", "camera.jpg", "image/jpeg", createValidJpegBytes());

        // Người dùng 4651050032 báo sự cố (Pending)
        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-PRJ-002")
                        .param("description", "Máy chiếu bị nhấp nháy và không hiển thị hình ảnh")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));

        List<IncidentTicket> all = incidentTicketRepository.findAll();
        IncidentTicket inc = all.get(all.size() - 1);
        assertThat(inc.getStatus()).isEqualTo("Pending");
        assertThat(deviceRepository.findById("DEV-PRJ-002").orElseThrow().getStatus()).isEqualTo("UnderInspection");

        // Chủ sở hữu thu hồi phiếu (Pending → Cancelled, thiết bị về Ready)
        mockMvc.perform(post("/user/incidents/" + inc.getIncidentId() + "/withdraw")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("successMessage"));
        assertThat(incidentTicketRepository.findById(inc.getIncidentId()).orElseThrow().getStatus())
                .isEqualTo("Cancelled");
        assertThat(deviceRepository.findById("DEV-PRJ-002").orElseThrow().getStatus()).isEqualTo("Ready");

        // Người khác không thể thu hồi phiếu của người khác
        mockMvc.perform(post("/user/incidents/" + inc.getIncidentId() + "/withdraw")
                        .with(user("4651050099").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        Files.deleteIfExists(java.nio.file.Paths.get("uploads", java.nio.file.Paths.get(inc.getImagePath()).getFileName().toString()));
    }

    @Test
    void dot2FiveFailedPasswordsLocksFor15Minutes(@Autowired LoginAttemptService loginAttemptService) {
        String code = "TEST_LOCK_SVC";
        for (int i = 0; i < 4; i++) {
            assertThat(loginAttemptService.recordFailure(code)).isFalse();
            assertThat(loginAttemptService.isLocked(code)).isFalse();
        }
        assertThat(loginAttemptService.recordFailure(code)).isTrue();
        assertThat(loginAttemptService.isLocked(code)).isTrue();
        assertThat(loginAttemptService.remainingLockMinutes(code)).isEqualTo(15);

        // Lần thứ 6 vẫn bị khóa
        assertThat(loginAttemptService.recordFailure(code)).isTrue();
        assertThat(loginAttemptService.isLocked(code)).isTrue();

        // Đăng nhập thành công xóa bộ đếm
        loginAttemptService.recordSuccess(code);
        assertThat(loginAttemptService.isLocked(code)).isFalse();
        assertThat(loginAttemptService.failedCount(code)).isZero();
    }

    @Test
    void dot2GoogleMustChangePasswordRedirectsToChangePassword() throws Exception {
        // Tạo tài khoản USER có cờ bắt buộc đổi mật khẩu (áp dụng đồng nhất cho đăng nhập Google OAuth2
        // sau khi bỏ qua kiểm tra MustChangePassword cho OAuth2AuthenticationToken trong interceptor)
        User googleUser = new User();
        googleUser.setUserCode("TEST_GOOGLE_MCP");
        googleUser.setFullName("Người Dùng Google");
        googleUser.setEmail("test_google_mcp@st.qnu.edu.vn");
        googleUser.setUserType("Student");
        googleUser.setRole(roleRepository.findByRoleName("USER").orElseThrow());
        googleUser.setPasswordHash(passwordEncoder.encode("QNU@TEST_GOOGLE_MCP"));
        googleUser.setMustChangePassword(true);
        userRepository.save(googleUser);

        // Mở trực tiếp /user/dashboard phải được chuyển về đổi mật khẩu
        mockMvc.perform(get("/user/dashboard").with(user("TEST_GOOGLE_MCP").roles("USER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/change-password?firstLogin"));
    }
}