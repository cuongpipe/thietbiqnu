package vn.qnu.edu.thietbiqnu.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.BorrowService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;
import vn.qnu.edu.thietbiqnu.service.DeviceService;
import vn.qnu.edu.thietbiqnu.service.ImageRetentionService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;
import vn.qnu.edu.thietbiqnu.service.QrCodeService;
import vn.qnu.edu.thietbiqnu.service.ReportService;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.service.UserService;

/**
 * Controller phân hệ Ban quản lý (Admin): thiết bị & xóa mềm Disposed (UC09, UC11), người dùng (UC12), ca học (UC13) và thống kê/báo cáo (UC14).
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AuthService authService;
    private final BorrowService borrowService;
    private final DeviceService deviceService;
    private final UserService userService;
    private final ConfigService configService;
    private final QrCodeService qrCodeService;
    private final ReportService reportService;
    private final IncidentService incidentService;
    private final ImageRetentionService imageRetentionService;
    private final AuditLogRepository auditLogRepository;

    @GetMapping("/incidents")
    public String incidentsPage(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("incidents", incidentService.findAllIncidents());
        return "admin/incidents";
    }

    @PostMapping("/incidents/clean-images")
    public String cleanOldImages(RedirectAttributes redirectAttributes) {
        ImageRetentionService.CleanResult result = imageRetentionService.cleanOldImages();
        StringBuilder msg = new StringBuilder("Đã dọn ").append(result.deleted()).append(" ảnh sự cố cũ hơn 12 tháng.");
        if (result.notFound() > 0) {
            msg.append(" (").append(result.notFound()).append(" file không còn tồn tại).");
        }
        if (result.errors() > 0) {
            msg.append(" (").append(result.errors()).append(" lỗi khi xóa file: ")
                    .append(String.join(", ", result.errorPaths())).append(").");
            redirectAttributes.addFlashAttribute("warningMessage", msg.toString());
        } else {
            redirectAttributes.addFlashAttribute("successMessage", msg.toString());
        }
        return "redirect:/admin/incidents";
    }

    // --- UC09 & UC11: Quản lý thiết bị, xuất tem QR PDF và ngừng sử dụng (Disposed) ---

    @GetMapping("/devices")
    public String listDevices(Authentication authentication,
                              @RequestParam(value = "roomId", required = false) Integer roomId,
                              @RequestParam(value = "groupType", required = false) String groupType,
                              @RequestParam(value = "status", required = false) String status,
                              Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("devices", deviceService.findAllDevices(roomId, groupType, status));
        model.addAttribute("rooms", configService.findAllRooms());
        model.addAttribute("categories", configService.findAllCategories());
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("selectedGroupType", groupType);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("isAdminView", true);
        model.addAttribute("lostHistory", auditLogRepository.findLostRelatedOrderByTimestampDesc(PageRequest.of(0, 20)).getContent());
        model.addAttribute("baseUrl", "/admin/devices");
        return "shared/devices";
    }

    @PostMapping("/devices/save")
    public String saveDevice(Authentication authentication,
                             @RequestParam("mode") String mode,
                             @RequestParam("deviceId") String deviceId,
                             @RequestParam("deviceName") String deviceName,
                             @RequestParam("categoryId") Integer categoryId,
                             @RequestParam("roomId") Integer roomId,
                             @RequestParam(value = "specifications", required = false) String specifications,
                             RedirectAttributes redirectAttributes) {
        try {
            if ("edit".equalsIgnoreCase(mode)) {
                deviceService.updateDevice(deviceId, deviceName, categoryId, roomId, specifications, authentication.getName());
                redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật thiết bị " + deviceId + ".");
            } else {
                deviceService.createDevice(deviceId, deviceName, categoryId, roomId, specifications, authentication.getName());
                redirectAttributes.addFlashAttribute("successMessage", "Đã thêm mới thiết bị " + deviceId.trim().toUpperCase() + ".");
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/devices";
    }

    @PostMapping("/devices/{deviceId}/reject-dispose")
    public String rejectDispose(Authentication authentication,
                                @PathVariable("deviceId") String deviceId,
                                @RequestParam("reason") String reason,
                                @RequestParam(value = "returnTo", required = false, defaultValue = "/admin/devices") String returnTo,
                                RedirectAttributes redirectAttributes) {
        try {
            deviceService.rejectDisposeAndReinspect(deviceId, reason, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã từ chối ngừng sử dụng " + deviceId + ", đưa thiết bị về UnderInspection và mở lại phiếu cho Kỹ thuật viên.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return deviceActionRedirect(returnTo);
    }

    @PostMapping("/devices/qr-pdf")
    public ResponseEntity<byte[]> exportQrPdf(@RequestParam(value = "deviceIds", required = false) List<String> deviceIds) {
        List<Device> devices = deviceService.findDevicesForQrPdf(deviceIds);
        byte[] pdfBytes = qrCodeService.exportDeviceQrPdf(devices);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tem-qr-thiet-bi.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @PostMapping("/devices/{deviceId}/dispose")
    public String disposeDevice(Authentication authentication,
                                @PathVariable("deviceId") String deviceId,
                                @RequestParam("reason") String reason,
                                @RequestParam(value = "returnTo", required = false, defaultValue = "/admin/devices") String returnTo,
                                RedirectAttributes redirectAttributes) {
        try {
            deviceService.disposeDevice(deviceId, reason, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã chuyển thiết bị " + deviceId + " sang trạng thái Ngừng sử dụng (Disposed).");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return deviceActionRedirect(returnTo);
    }

    private String deviceActionRedirect(String returnTo) {
        return "redirect:" + ("/admin/incidents".equals(returnTo) ? "/admin/incidents" : "/admin/devices");
    }

    @PostMapping("/devices/{deviceId}/find-lost")
    public String findLostDevice(Authentication authentication,
                                 @PathVariable("deviceId") String deviceId,
                                 @RequestParam("notes") String notes,
                                 RedirectAttributes redirectAttributes) {
        try {
            deviceService.findDeviceLost(deviceId, notes, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã tìm lại thiết bị " + deviceId + ", chuyển về Sẵn sàng (Ready).");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/devices";
    }

    @PostMapping("/devices/{deviceId}/dispose-lost")
    public String disposeLostDevice(Authentication authentication,
                                    @PathVariable("deviceId") String deviceId,
                                    @RequestParam("notes") String notes,
                                    RedirectAttributes redirectAttributes) {
        try {
            deviceService.disposeLostDevice(deviceId, notes, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã xác nhận ngừng sử dụng thiết bị bị mất " + deviceId + " (Disposed).");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/devices";
    }

    // --- UC12: Quản lý người dùng & Import danh sách SV/GV ---

    @GetMapping("/users")
    public String listUsers(Authentication authentication,
                            @RequestParam(value = "keyword", required = false) String keyword,
                            @RequestParam(value = "role", required = false) String role,
                            Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("users", userService.searchUsers(keyword, role));
        model.addAttribute("roles", userService.findAllRoles());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRole", role);
        return "admin/users";
    }

    @PostMapping("/users/create")
    public String createUser(Authentication authentication,
                             @RequestParam("userCode") String userCode,
                             @RequestParam("fullName") String fullName,
                             @RequestParam("email") String email,
                             @RequestParam(value = "password", required = false) String password,
                             @RequestParam("roleName") String roleName,
                             @RequestParam(value = "userType", required = false) String userType,
                             @RequestParam(value = "mustChangePassword", defaultValue = "false") boolean mustChangePassword,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.createUser(userCode, fullName, email, password, roleName, userType, mustChangePassword, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã tạo tài khoản " + userCode.trim() + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/update")
    public String updateUser(Authentication authentication,
                             @RequestParam("userId") Integer userId,
                             @RequestParam("fullName") String fullName,
                             @RequestParam("email") String email,
                             @RequestParam(value = "userType", required = false) String userType,
                             @RequestParam("roleName") String roleName,
                             @RequestParam(value = "newPassword", required = false) String newPassword,
                             @RequestParam(value = "mustChangePassword", defaultValue = "false") boolean mustChangePassword,
                             RedirectAttributes redirectAttributes) {
        try {
            userService.updateUser(userId, fullName, email, userType, roleName, newPassword, mustChangePassword, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật thông tin tài khoản.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{userId}/toggle-lock")
    public String toggleAdminLock(Authentication authentication,
                                  @PathVariable("userId") Integer userId,
                                  RedirectAttributes redirectAttributes) {
        try {
            userService.toggleAdminLock(userId, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái khóa hành chính.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/import")
    public String importUsers(Authentication authentication,
                              @RequestParam("file") MultipartFile file,
                              RedirectAttributes redirectAttributes) {
        try {
            UserService.ImportResult result = userService.importUsersFromFile(file, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã import thành công " + result.importedCount() + " tài khoản (mật khẩu mặc định QNU@[Mã], ép đổi lần đầu).");
            if (!result.errors().isEmpty()) {
                redirectAttributes.addFlashAttribute("importErrors", result.errors());
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/users/import-sample.xlsx")
    public ResponseEntity<byte[]> downloadSampleXlsx() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mau-import-nguoi-dung.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(userService.generateSampleImportXlsx());
    }

    @GetMapping("/users/import-sample.csv")
    public ResponseEntity<byte[]> downloadSampleCsv() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"mau-import-nguoi-dung.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(userService.generateSampleImportCsv());
    }

    // --- UC13: Cấu hình Ca học & Danh mục Phòng học / Loại thiết bị ---

    @GetMapping("/config")
    public String configPage(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("rooms", configService.findAllRooms());
        model.addAttribute("categories", configService.findAllCategories());
        model.addAttribute("shifts", configService.findAllShifts());
        return "admin/config";
    }

    @PostMapping("/config/rooms")
    public String saveRoom(Authentication authentication,
                           @RequestParam(value = "roomId", required = false) Integer roomId,
                           @RequestParam("roomName") String roomName,
                           @RequestParam("building") String building,
                           @RequestParam("roomType") String roomType,
                           RedirectAttributes redirectAttributes) {
        try {
            configService.saveRoom(roomId, roomName, building, roomType, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu thông tin phòng học.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/config";
    }

    @PostMapping("/config/categories")
    public String saveCategory(Authentication authentication,
                               @RequestParam(value = "categoryId", required = false) Integer categoryId,
                               @RequestParam("categoryName") String categoryName,
                               @RequestParam("groupType") String groupType,
                               RedirectAttributes redirectAttributes) {
        try {
            configService.saveCategory(categoryId, categoryName, groupType, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu thông tin loại thiết bị.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/config";
    }

    @PostMapping("/config/shifts")
    public String saveShift(Authentication authentication,
                            @RequestParam(value = "shiftId", required = false) Integer shiftId,
                            @RequestParam("shiftName") String shiftName,
                            @RequestParam("startTime") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
                            @RequestParam("endTime") @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
                            RedirectAttributes redirectAttributes) {
        try {
            configService.saveShift(shiftId, shiftName, startTime, endTime, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã lưu cấu hình ca học.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/config";
    }

    // --- UC14: Thống kê thiết bị, tra cứu AuditLogs và xuất báo cáo Excel/PDF ---

    @GetMapping("/reports")
    public String reportsPage(Authentication authentication,
                              @RequestParam(value = "roomId", required = false) Integer roomId,
                              @RequestParam(value = "keyword", required = false) String keyword,
                              @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                              @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                              Model model) {
        var roomDevices = reportService.getDevicesByRoom(roomId);
        var maintenanceDevices = roomDevices.stream()
                .filter(d -> "Maintenance".equalsIgnoreCase(d.getStatus()))
                .toList();
        var disposedDevices = roomDevices.stream()
                .filter(d -> d.isDisposed())
                .toList();
        var borrowTickets = reportService.getBorrowTicketHistory(roomId, fromDate, toDate);

        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("rooms", configService.findAllRooms());
        model.addAttribute("stats", reportService.getSummaryStats(roomDevices, borrowTickets));
        model.addAttribute("borrowTickets", borrowTickets);
        model.addAttribute("overdueMinutesByTicket", borrowService.getOpenOverdueMinutesByTicket(borrowTickets));
        model.addAttribute("maintenanceDevices", maintenanceDevices);
        model.addAttribute("disposedDevices", disposedDevices);
        model.addAttribute("hasIncidentPdfData",
                reportService.hasIncidentOrDisposeData(roomId, maintenanceDevices, disposedDevices));
        model.addAttribute("auditLogs", reportService.searchAuditLogs(keyword, fromDate, toDate));
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        return "admin/reports";
    }

    @GetMapping("/reports/excel")
    public Object exportExcel(
            @RequestParam(value = "roomId", required = false) Integer roomId,
            @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            RedirectAttributes redirectAttributes) {
        try {
            byte[] bytes = reportService.exportBorrowExcel(roomId, fromDate, toDate);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bao-cao-muon-tra.xlsx\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(bytes);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/reports";
        }
    }

    @GetMapping("/reports/pdf")
    public Object exportPdf(
            @RequestParam(value = "roomId", required = false) Integer roomId,
            RedirectAttributes redirectAttributes) {
        try {
            byte[] bytes = reportService.exportIncidentDisposePdf(roomId);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bien-ban-su-co-thiet-bi.pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(bytes);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/reports";
        }
    }
}