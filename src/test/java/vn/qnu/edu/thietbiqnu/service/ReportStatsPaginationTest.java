package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.ReportService.DashboardReportStats;
import vn.qnu.edu.thietbiqnu.service.ReportService.RoomUsageStat;

/**
 * Integration test cho nghi trang /admin/reports chi tinh thong ke tren cac
 * phieu cua trang dang xem (borrowPage.getContent()), khong phai toan bo du lieu.
 *
 * <p>Dieu chinh: khong biet truoc so luong phieu da co san trong DB (do du lieu
 * thuc te), nen thay neu kiem tra so tuyet doi 60, test kiem tra:
 *   + stats o trang 0 == stats o trang 1 (khong bi chenh lech theo trang)
 *   + stats o moi trang == ground-truth duoc tinh tren toan bo du lieu
 *     (ReportService.getSummaryStats(roomId, fromDate, toDate)).
 */
@SpringBootTest
@Transactional
class ReportStatsPaginationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private BorrowTicketRepository borrowTicketRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ShiftConfigRepository shiftConfigRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ReportService reportService;

    private MockMvc mockMvc;
    private User admin;
    private vn.qnu.edu.thietbiqnu.entity.Room r301;
    private vn.qnu.edu.thietbiqnu.entity.Room r302;
    private Device devPrj;
    private Device devTv;
    private ShiftConfig shiftSang;
    private Role roleUser;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        roleUser = roleRepository.findByRoleName("USER").orElseThrow();
        Role adminRole = roleRepository.findByRoleName("ADMIN").orElseThrow();

        admin = new User();
        admin.setUserCode("RPT_ADMIN");
        admin.setFullName("Report Admin");
        admin.setEmail("rpt_admin@qnu.edu.vn");
        admin.setPasswordHash(passwordEncoder.encode("QNU@RPT_ADMIN"));
        admin.setUserType("Staff");
        admin.setRole(adminRole);
        admin.setMustChangePassword(false);
        userRepository.save(admin);

        r301 = roomRepository.findById(1).orElseThrow();
        r302 = roomRepository.findById(2).orElseThrow();
        devPrj = deviceRepository.findById("DEV-PRJ-002").orElseThrow();
        devTv = deviceRepository.findById("DEV-TV-001").orElseThrow();
        shiftSang = shiftConfigRepository.findById(1).orElseThrow();

        userRepository.flush();
        deviceRepository.flush();
        shiftConfigRepository.flush();
    }

    private MvcResult reportsPage(int page, Integer roomId, LocalDate fromDate, LocalDate toDate) throws Exception {
        var builder = get("/admin/reports")
                .param("page", String.valueOf(page))
                .with(user(admin.getUserCode()).roles("ADMIN"));
        if (roomId != null) {
            builder.param("roomId", String.valueOf(roomId));
        }
        if (fromDate != null) {
            builder.param("fromDate", fromDate.toString());
        }
        if (toDate != null) {
            builder.param("toDate", toDate.toString());
        }
        return mockMvc.perform(builder).andReturn();
    }

    private DashboardReportStats stats(MvcResult result) {
        return (DashboardReportStats) result.getModelAndView().getModelMap().get("stats");
    }

    /**
     * Tao so luong phieu muon. Thoi gian muon duoc dieu chinh de dieu khien
     * phan trang (size=50): ca cung gio muon lon hon xuat hien tren trang 0.
     */
    private void createTickets(int count, LocalDateTime base, IntUnaryOperator offsetMinutes,
                               IntFunction<vn.qnu.edu.thietbiqnu.entity.Room> roomFor,
                               IntFunction<Device> deviceFor,
                               IntFunction<ShiftConfig> shiftFor,
                               int userIndexOffset) {
        List<BorrowTicket> tickets = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int idx = userIndexOffset + i;
            User borrower = new User();
            borrower.setUserCode("SV_" + String.format("%03d", idx));
            borrower.setFullName("Sinh vien " + idx);
            borrower.setEmail("sv" + idx + "@st.qnu.edu.vn");
            borrower.setPasswordHash(passwordEncoder.encode("QNU@SV_" + String.format("%03d", idx)));
            borrower.setUserType("Student");
            borrower.setRole(roleUser);
            borrower.setMustChangePassword(false);
            borrower = userRepository.save(borrower);

            LocalDateTime borrowTime = base.plusMinutes(offsetMinutes.applyAsInt(i));
            BorrowTicket t = new BorrowTicket();
            t.setBorrower(borrower);
            t.setDevice(deviceFor.apply(i));
            t.setRoom(roomFor.apply(i));
            t.setShift(shiftFor.apply(i));
            t.setBorrowTime(borrowTime);
            t.setDeadlineTime(borrowTime.plusHours(3));
            if (i % 5 == 0) {
                t.setReturnTime(borrowTime.plusHours(2)); // tra som, khong qua han
                t.setStatus("Completed");
            } else {
                t.setReturnTime(null);
                t.setStatus("Borrowing");
            }
            tickets.add(t);
        }
        borrowTicketRepository.saveAll(tickets);
        borrowTicketRepository.flush();
    }

    private void markLate(int countFromLatest) {
        List<BorrowTicket> all = borrowTicketRepository.findAll();
        all.sort((a, b) -> b.getBorrowTime().compareTo(a.getBorrowTime()));
        int marked = 0;
        for (BorrowTicket b : all) {
            if (b.getReturnTime() == null) {
                b.setReturnTime(b.getBorrowTime().plusHours(4)); // sau han
                b.setStatus("Completed");
                if (++marked >= countFromLatest) {
                    break;
                }
            }
        }
        borrowTicketRepository.saveAll(all);
        borrowTicketRepository.flush();
    }

    private static java.util.Map<String, Long> toMap(List<RoomUsageStat> stats) {
        java.util.Map<String, Long> m = new java.util.LinkedHashMap<>();
        for (RoomUsageStat s : stats) {
            m.put(s.roomName(), s.borrowCount());
        }
        return m;
    }

    private void assertStatsEqualGroundTruth(DashboardReportStats pageStats, DashboardReportStats truth) {
        assertThat(pageStats.totalBorrows()).isEqualTo(truth.totalBorrows());
        assertThat(pageStats.lateBorrows()).isEqualTo(truth.lateBorrows());
        assertThat(pageStats.lateRatePercent()).isEqualTo(truth.lateRatePercent());
        assertThat(toMap(pageStats.roomUsage())).isEqualTo(toMap(truth.roomUsage()));
    }

    @Test
    void statsAreSameAcrossPagesAndCountAllTickets() throws Exception {
        // 60 phieu: 30 o phong A2-301, 30 o phong A2-302.
        // Trang 0 (50 phieu moi nhat), trang 1 (10 phieu cu nhat).
        LocalDateTime base = LocalDateTime.of(2026, 6, 1, 8, 0);

        createTickets(50, base, i -> i,
                i -> i < 30 ? r301 : r302,
                i -> i < 30 ? devPrj : devTv,
                i -> i % 2 == 0 ? shiftSang : shiftSang, 0);

        createTickets(10, base, i -> -(i + 1),
                i -> r302,
                i -> devTv,
                i -> shiftSang, 100);

        markLate(5);

        MvcResult page0 = reportsPage(0, null, null, null);
        MvcResult page1 = reportsPage(1, null, null, null);

        DashboardReportStats s0 = stats(page0);
        DashboardReportStats s1 = stats(page1);

        // Ground truth: toan bo du lieu (khong phan trang).
        DashboardReportStats truth = reportService.getSummaryStats(null, null, null);

        // Nghi vien SAI (truoc sua): trang 0 tinh 50, trang 1 tinh 10 -> khac nhau va khac truth.
        // Sau sua: ca 2 trang bang nhau va bang truth (tinh du toan bo).
        assertThat(s0.totalBorrows()).isEqualTo(s1.totalBorrows());
        assertStatsEqualGroundTruth(s0, truth);
        assertStatsEqualGroundTruth(s1, truth);
    }

    @Test
    void statsSameAcrossPagesWhenFilteredByRoomAndDate() throws Exception {
        // Het 60 phieu o phong A2-301, bo loc theo roomId va khoang ngay.
        LocalDateTime base = LocalDateTime.of(2026, 6, 1, 8, 0);

        createTickets(50, base, i -> i,
                i -> r301, i -> devPrj, i -> shiftSang, 0);
        createTickets(10, base, i -> -(i + 1),
                i -> r301, i -> devPrj, i -> shiftSang, 100);

        markLate(3);

        LocalDate from = base.toLocalDate().minusDays(1);
        LocalDate to = base.toLocalDate().plusDays(1);

        // Bo loc phong A2-301 va khoang ngay chua tat ca -> ca 2 trang bang truth (loc).
        MvcResult page0 = reportsPage(0, r301.getRoomId(), from, to);
        MvcResult page1 = reportsPage(1, r301.getRoomId(), from, to);

        DashboardReportStats s0 = stats(page0);
        DashboardReportStats s1 = stats(page1);
        DashboardReportStats truth = reportService.getSummaryStats(r301.getRoomId(), from, to);

        assertThat(s0.totalBorrows()).isEqualTo(s1.totalBorrows());
        assertStatsEqualGroundTruth(s0, truth);
        assertStatsEqualGroundTruth(s1, truth);

        // roomUsage chi con 1 phong A2-301.
        assertThat(s0.roomUsage()).hasSize(1);
        assertThat(s1.roomUsage()).hasSize(1);
        assertThat(s0.roomUsage().get(0).roomName()).isEqualTo("A2-301");

        // Khoang ngay rong -> ca 2 trang tinh 0, bang truth rong.
        MvcResult empty0 = reportsPage(0, r301.getRoomId(), LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 2));
        MvcResult empty1 = reportsPage(1, r301.getRoomId(), LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 2));
        DashboardReportStats emptyTruth = reportService.getSummaryStats(r301.getRoomId(),
                LocalDate.of(2020, 1, 1), LocalDate.of(2020, 1, 2));
        assertStatsEqualGroundTruth(stats(empty0), emptyTruth);
        assertStatsEqualGroundTruth(stats(empty1), emptyTruth);
    }
}
