package vn.qnu.edu.thietbiqnu.controller;

import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.BorrowService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;
import vn.qnu.edu.thietbiqnu.service.DeviceService;
import vn.qnu.edu.thietbiqnu.service.GroqAiService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;
import vn.qnu.edu.thietbiqnu.service.QrCodeService;
import vn.qnu.edu.thietbiqnu.service.UserService;

/**
 * Controller phân hệ Người sử dụng thiết bị (Sinh viên, Giảng viên): tra cứu ẩn danh, QR tài khoản, báo hỏng tại chỗ và Trợ lý AI (UC01, UC02, UC03).
 */
@Controller
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserPortalController {

    private final AuthService authService;
    private final BorrowService borrowService;
    private final DeviceService deviceService;
    private final ConfigService configService;
    private final QrCodeService qrCodeService;
    private final IncidentService incidentService;
    private final GroqAiService groqAiService;
    private final BorrowTicketRepository borrowTicketRepository;
    private final UserService userService;

    public record AiChatRequest(String question) {
    }

    /**
     * Entry hiển thị lịch sử báo mất của USER, ánh xạ từ BorrowTicket để tránh sai lệch do AuditLog.user là tác vụ thực hiện (storekeeper/admin), không phải borrower.
     */
    public record LostHistoryEntry(
            java.time.LocalDateTime timestamp,
            String userCode,
            String action,
            String details
    ) {
    }

    /**
     * Dữ liệu tra cứu thiết bị trả về cho giao diện quét QR, ẩn hoàn toàn thông tin người mượn (BR-14).
     */
    public record DeviceLookupResponse(
            String deviceId,
            String deviceName,
            String categoryName,
            String groupType,
            String roomName,
            String building,
            String specifications,
            String status
    ) {
    }

    /**
     * Hiển thị cổng tra cứu thiết bị di động, lọc theo phòng học và mã QR tài khoản cá nhân (UC01).
     */
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication,
                            @RequestParam(value = "roomId", required = false) Integer roomId,
                            @RequestParam(value = "q", required = false) String queryCode,
                            Model model) {
        User currentUser = authService.getByUserCode(authentication.getName());
        String accountQrCode = currentUser.getAccountQrContent();

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("accountQrCode", accountQrCode);
        model.addAttribute("accountQrBase64",
                (accountQrCode == null || accountQrCode.isBlank())
                        ? null
                        : qrCodeService.generateQrBase64(accountQrCode, 220));
        model.addAttribute("rooms", configService.findAllRooms());
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("devices", deviceService.findActiveDevicesForLookup(roomId));
        var borrowHistory = borrowService.getUserBorrowHistory(currentUser.getUserId());
        model.addAttribute("borrowHistory", borrowHistory);
        model.addAttribute("overdueMinutesByTicket", borrowService.getOpenOverdueMinutesByTicket(borrowHistory));
        model.addAttribute("queryCode", queryCode);
        model.addAttribute("lostHistory", findLostHistory(currentUser));

        if (queryCode != null && !queryCode.isBlank()) {
            try {
                model.addAttribute("scannedDevice", deviceService.findActiveDeviceForLookup(queryCode));
            } catch (IllegalArgumentException ex) {
                model.addAttribute("lookupError", ex.getMessage());
            }
        }
        return "user/dashboard";
    }

    /**
     * Danh mục thiết bị đầy đủ cho người dùng (xem tra cứu + lịch sử báo mất) (UC01).
     */
    @GetMapping("/devices")
    public String userDevices(Authentication authentication,
                              @RequestParam(value = "roomId", required = false) Integer roomId,
                              @RequestParam(value = "groupType", required = false) String groupType,
                              @RequestParam(value = "status", required = false) String status,
                              Model model) {
        User currentUser = authService.getByUserCode(authentication.getName());
        model.addAttribute("currentUser", currentUser);
        List<Device> devices = deviceService.findAllDevices(roomId, groupType, status);
        devices.removeIf(Device::isDisposed);
        model.addAttribute("devices", devices);
        model.addAttribute("rooms", configService.findAllRooms());
        model.addAttribute("categories", configService.findAllCategories());
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("selectedGroupType", groupType);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("isAdminView", false);
        model.addAttribute("lostHistory", findLostHistory(currentUser));
        model.addAttribute("baseUrl", "/user/devices");
        return "shared/devices";
    }

    private List<LostHistoryEntry> findLostHistory(User user) {
        return borrowTicketRepository.findLostTicketsByBorrower(
                        user.getUserId(), org.springframework.data.domain.PageRequest.of(0, 20))
                .stream()
                .map(ticket -> new LostHistoryEntry(
                        ticket.getReturnTime() != null ? ticket.getReturnTime() : ticket.getBorrowTime(),
                        ticket.getBorrower().getUserCode(),
                        "BAO_MAT_THIET_BI",
                        "Thiết bị " + ticket.getDevice().getDeviceId() + " (Phòng " + ticket.getRoom().getRoomName()
                                + ") - " + (ticket.getNotes() != null ? ticket.getNotes() : "")
                ))
                .toList();
    }

    /**
     * API JSON giải mã nhanh khi camera html5-qrcode nhận diện mã QR thiết bị (NFR-01.1, BR-14).
     */
    @GetMapping("/api/devices/lookup")
    @ResponseBody
    public ResponseEntity<?> lookupDevice(@RequestParam("code") String code) {
        try {
            Device d = deviceService.findActiveDeviceForLookup(code);
            return ResponseEntity.ok(new DeviceLookupResponse(
                    d.getDeviceId(),
                    d.getDeviceName(),
                    d.getCategory().getCategoryName(),
                    d.getCategory().getGroupType(),
                    d.getRoom().getRoomName(),
                    d.getRoom().getBuilding(),
                    d.getSpecifications() != null ? d.getSpecifications() : "Chưa cập nhật",
                    d.getStatus()
            ));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * Tiếp nhận báo hỏng tại chỗ cho thiết bị cố định kèm ảnh chụp trực tiếp từ camera sau (UC02, BR-10).
     */
    @PostMapping("/report-incident")
    public String reportIncident(Authentication authentication,
                                 @RequestParam("deviceId") String deviceId,
                                 @RequestParam("description") String description,
                                 @RequestParam("photo") MultipartFile photo,
                                 RedirectAttributes redirectAttributes) {
        try {
            IncidentTicket ticket = incidentService.reportFixedDeviceIncident(
                    deviceId, description, photo, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã gửi báo hỏng #INC-" + ticket.getIncidentId() + " cho thiết bị "
                            + ticket.getDevice().getDeviceId() + ". Kỹ thuật viên đã nhận thông báo.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/user/dashboard";
    }

    /**
     * API hỏi đáp Trợ lý AI Chatbot tra cứu thiết bị và gợi ý phòng trống trong ca (UC03, NFR-01.3).
     * Giới hạn câu hỏi 500 ký tự và 5 yêu cầu/phút mỗi tài khoản (backend, không phụ thuộc trình duyệt).
     */
    @PostMapping("/api/ai-chat")
    @ResponseBody
    public ResponseEntity<?> askAi(Authentication authentication,
                                   @RequestBody AiChatRequest request) {
        try {
            String userCode = authentication != null ? authentication.getName() : null;
            String answer = groqAiService.askAssistant(request != null ? request.question() : "", userCode);
            return ResponseEntity.ok(Map.of("answer", answer));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * Danh sách phiếu sự cố mà người dùng hiện tại đã báo ("Phiếu tôi đã báo") (UC02).
     */
    @GetMapping("/incidents")
    public String myIncidents(Authentication authentication, Model model) {
        User currentUser = authService.getByUserCode(authentication.getName());
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("incidents", incidentService.findIncidentsReportedBy(currentUser.getUserId()));
        return "user/incidents";
    }

    /**
     * Người dùng thu hồi phiếu sự cố đã báo của mình (Pending → Cancelled, thiết bị về Ready).
     */
    @PostMapping("/incidents/{incidentId}/withdraw")
    public String withdrawIncident(Authentication authentication,
                                   @PathVariable("incidentId") Integer incidentId,
                                   RedirectAttributes redirectAttributes) {
        try {
            incidentService.withdrawIncident(incidentId, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã thu hồi phiếu sự cố #INC-" + incidentId + ".");
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/user/incidents";
    }

    /**
     * Cấp lại mã QR tài khoản cá nhân: sinh qrToken mới, lưu DB, invalidate phiên cũ,
     * sau đó redirect về trang cá nhân kèm flash message (UC01).
     */
    @PostMapping("/qr/reset")
    public String resetQrToken(Authentication authentication,
                               RedirectAttributes redirectAttributes) {
        User currentUser = authService.getByUserCode(authentication.getName());
        userService.resetQrToken(currentUser.getUserId().longValue());
        redirectAttributes.addFlashAttribute("successMessage",
                "Đã cấp lại mã QR mới. Mã cũ không còn hiệu lực.");
        return "redirect:/user/dashboard";
    }
}