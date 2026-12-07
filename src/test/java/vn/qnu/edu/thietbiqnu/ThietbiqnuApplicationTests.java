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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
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

@SpringBootTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.MariaDBDialect")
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

    @Test
    void ch1AuthAndRbacChecks() throws Exception {
        // Tạo tài khoản kiểm thử cô lập trong transaction rollback để không phụ thuộc mật khẩu đã đổi tay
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

        mockMvc.perform(formLogin("/login").user("4651050099").password("QNU@4651050099"))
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
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mượn lúc")));
        mockMvc.perform(get("/storekeeper/dashboard").with(user("KHO01").roles("STOREKEEPER")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Mượn lúc / Hạn trả")));
        mockMvc.perform(get("/admin/reports").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lịch sử phiếu mượn")));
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

        // Storekeeper tạo mới thiết bị và xuất tem QR PDF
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

        // Storekeeper không có quyền gọi endpoint Disposed (403)
        mockMvc.perform(post("/admin/devices/DEV-TEST-99/dispose")
                        .with(user("KHO01").roles("STOREKEEPER"))
                        .with(csrf())
                        .param("reason", "Thử vượt quyền"))
                .andExpect(status().isForbidden());

        // Admin không được chuyển Ready thẳng sang Disposed
        mockMvc.perform(post("/admin/devices/DEV-TEST-99/dispose")
                        .with(user("ADMIN01").roles("ADMIN"))
                        .with(csrf())
                        .param("reason", "Chưa qua Maintenance"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        // Sau khi thiết bị ở trạng thái Maintenance, Admin có thể từ chối để đưa về UnderInspection
        Device d = deviceRepository.findById("DEV-TEST-99").orElseThrow();
        IncidentTicket priorIncident = new IncidentTicket();
        priorIncident.setReporter(userRepository.findByUserCode("KTV01").orElseThrow());
        priorIncident.setDevice(d);
        priorIncident.setDescription("Thiết bị cần được kiểm tra lại sau bảo trì.");
        priorIncident.setImagePath("/uploads/incidents/original-proof.jpg");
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
        assertThat(reopened.getImagePath()).isEqualTo("/uploads/incidents/original-proof.jpg");
        assertThat(reopened.getAdminReviewNote()).isEqualTo("Vẫn có thể thay linh kiện, kiểm tra lại");

        mockMvc.perform(get("/admin/incidents").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vẫn có thể thay linh kiện, kiểm tra lại")));
        mockMvc.perform(get("/technician/dashboard").with(user("KTV01").roles("TECHNICIAN")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Vẫn có thể thay linh kiện, kiểm tra lại")));

        // Chuyển lại Maintenance để test Admin xác nhận Disposed và UC01 tự ẩn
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

        // Chặn ca học chồng chéo giờ với Ca Sáng (06:00 - 11:50)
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

        // BR-09: Ngoài khung giờ ca học phải bị từ chối
        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", outsideShift))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BR-09");

        // BR-07: Không được cấp phát thiết bị cố định
        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-PRJ-002", "USR-4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BR-07");

        // UC04 + BR-01: Cấp phát 2 bước thành công, hạn trả tự động 11:50
        BorrowTicket ticket = borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", morningBorrow);
        assertThat(ticket.getStatus()).isEqualTo("Borrowing");
        assertThat(ticket.getDeadlineTime()).isEqualTo(LocalDateTime.of(today, LocalTime.of(11, 50)));
        assertThat(deviceRepository.findById("DEV-MIC-01").orElseThrow().getStatus()).isEqualTo("InUse");

        // BR-05: Không được mượn thêm thiết bị khác khi chưa trả phiếu hiện tại
        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-REM-02", "USR-4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("BR-05");

        // BR-03: Quá mốc 11:50 (11:51 - không ân hạn), tác vụ ngầm chuyển sang Overdue
        int marked = borrowService.markOverdueTicketsAt(LocalDateTime.of(today, LocalTime.of(11, 51)));
        assertThat(marked).isEqualTo(1);
        assertThat(borrowTicketRepository.findById(ticket.getTicketId()).orElseThrow().getStatus()).isEqualTo("Overdue");

        // UC05 + BR-04: Trả trễ cộng +1 điểm phạt; đủ 3 lần tự động khóa quyền mượn
        BorrowService.ReturnResult r1 = borrowService.returnDeviceHealthyAt(
                "DEV-MIC-01", "KHO01", LocalDateTime.of(today, LocalTime.of(11, 55)));
        assertThat(r1.late()).isTrue();
        assertThat(r1.penaltyCount()).isEqualTo(1);
        assertThat(r1.borrowLocked()).isFalse();

        // Lần trễ 2 (Ca Chiều 13:00 -> trả 18:00)
        borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", LocalDateTime.of(today, LocalTime.of(13, 0)));
        BorrowService.ReturnResult r2 = borrowService.returnDeviceHealthyAt(
                "DEV-MIC-01", "KHO01", LocalDateTime.of(today, LocalTime.of(18, 0)));
        assertThat(r2.penaltyCount()).isEqualTo(2);
        assertThat(r2.borrowLocked()).isFalse();

        // Lần trễ 3 (Ca Tối 19:00 -> trả 22:05) -> Tự động khóa 3-Strike
        borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", LocalDateTime.of(today, LocalTime.of(19, 0)));
        BorrowService.ReturnResult r3 = borrowService.returnDeviceHealthyAt(
                "DEV-MIC-01", "KHO01", LocalDateTime.of(today, LocalTime.of(22, 5)));
        assertThat(r3.penaltyCount()).isEqualTo(3);
        assertThat(r3.borrowLocked()).isTrue();

        // Bị khóa 3-Strike không được mượn mới nhưng vẫn truy cập được /user/dashboard (UC15)
        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-MIC-01", "USR-4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("3-Strike");

        // Mã tài khoản không có tiền tố USR- phải bị từ chối
        assertThatThrownBy(() -> borrowService.borrowDeviceAt("DEV-MIC-01", "4651050032", "KHO01", morningBorrow))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("USR-");
        mockMvc.perform(get("/user/dashboard").with(user("4651050032").roles("USER")))
                .andExpect(status().isOk());

        // UC07: Cán bộ kho mở khóa 3-Strike và reset PenaltyCount = 0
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

        // UC07 3a: Không được mở khóa tài khoản bị khóa hành chính bởi Admin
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
        // Đảm bảo thiết bị test ở trạng thái Ready trong transaction cô lập
        Device prj = deviceRepository.findById("DEV-PRJ-002").orElseThrow();
        prj.setStatus("Ready");
        deviceRepository.save(prj);

        MockMultipartFile photo = new MockMultipartFile(
                "photo", "camera.jpg", "image/jpeg", "fake-image-bytes".getBytes(StandardCharsets.UTF_8));

        // UC02 + BR-10: Mô tả dưới 10 ký tự bị từ chối
        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-PRJ-002")
                        .param("description", "Ngắn")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        // UC02 + BR-10: Thiết bị luân chuyển không được báo hỏng qua luồng tại chỗ
        mockMvc.perform(multipart("/user/report-incident")
                        .file(photo)
                        .param("deviceId", "DEV-MIC-01")
                        .param("description", "Micro bị mất tiếng khi nói thử")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        // UC02 hợp lệ cho thiết bị cố định DEV-PRJ-002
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

        // UC10: Kỹ thuật viên xử lý Resolved -> Thiết bị về Ready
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

        // UC06 + BR-06: Thu hồi hư hỏng thiết bị luân chuyển -> InspectionRequired, không phạt điểm hỏng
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

        // Kiểm tra SSE phân quyền RBAC
        mockMvc.perform(get("/sse/events").with(user("4651050032").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/sse/events").with(user("KTV01").roles("TECHNICIAN")))
                .andExpect(status().isOk());

        // Dọn file ảnh test tạo ra trên ổ đĩa
        Files.deleteIfExists(Paths.get("uploads", "incidents", Paths.get(inc1.getImagePath()).getFileName().toString()));
        Files.deleteIfExists(Paths.get("uploads", "incidents", Paths.get(inc2.getImagePath()).getFileName().toString()));
    }

    @Test
    void ch5AiInventoryAndReportsWorkflow() throws Exception {
        // UC03: Ngữ cảnh AI chứa phòng/thiết bị thực tế và ẩn danh người mượn
        String aiContext = groqAiService.buildRealtimeDatabaseContext();
        assertThat(aiContext).contains("DEV-PRJ-002").doesNotContain("Long Quốc Cường");

        mockMvc.perform(post("/user/api/ai-chat")
                        .with(user("4651050032").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Phòng A2-301 có máy chiếu không?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").isNotEmpty());

        // UC08 + BR-12: Kiểm kê phòng A2-301 phân loại Khớp / Thiếu (Đang cho mượn) / Sai phòng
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

        // UC14 + BR-13: Thống kê, RBAC và Xuất Excel (.xlsx) / PDF
        mockMvc.perform(get("/admin/reports").with(user("KHO01").roles("STOREKEEPER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/reports").with(user("ADMIN01").roles("ADMIN")))
                .andExpect(status().isOk());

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
}
