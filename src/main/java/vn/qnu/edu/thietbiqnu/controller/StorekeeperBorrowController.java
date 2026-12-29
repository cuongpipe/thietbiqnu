package vn.qnu.edu.thietbiqnu.controller;

import java.time.Clock;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.BorrowService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;

/**
 * Controller màn hình Quét mã QR tập trung tại Phòng trực (cấp phát 2 bước, thu hồi, ghi nhận hư hỏng) và mở khóa 3-Strike (UC04, UC05, UC06, UC07).
 */
@Controller
@RequestMapping("/storekeeper")
@RequiredArgsConstructor
public class StorekeeperBorrowController {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final AuthService authService;
    private final BorrowService borrowService;
    private final IncidentService incidentService;
    private final Clock clock;

    /**
     * Hiển thị màn hình Quét mã QR tập trung tại Phòng trực và danh sách phiếu mượn đang mở trong ca.
     */
    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("stats", borrowService.getDashboardStats());
        var openTickets = borrowService.getOpenBorrowTickets();
        model.addAttribute("openTickets", openTickets);
        model.addAttribute("overdueMinutesByTicket", borrowService.getOpenOverdueMinutesByTicket(openTickets));
        model.addAttribute("activeShift", borrowService.findActiveShift(LocalTime.now(clock)).orElse(null));
        return "storekeeper/dashboard";
    }

    /**
     * API giải mã QR thiết bị luân chuyển (tự phân luồng Cấp phát hoặc Thu hồi).
     */
    @GetMapping("/api/scan-device")
    @ResponseBody
    public ResponseEntity<?> scanDevice(@RequestParam("code") String code) {
        try {
            return ResponseEntity.ok(borrowService.inspectDeviceForCounter(code));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * API giải mã QR tài khoản người mượn: code là qrToken thuần, tra người dùng qua findByQrToken
     * và kiểm tra điều kiện 3-Strike (UC04, BR-04, BR-05).
     */
    @GetMapping("/api/scan-user")
    @ResponseBody
    public ResponseEntity<?> scanUser(@RequestParam("code") String code) {
        try {
            return ResponseEntity.ok(borrowService.inspectUserForCounter(code));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * Xác nhận cấp phát thiết bị luân chuyển theo quy trình 2 bước (UC04, BR-01, BR-09, BR-11).
     */
    @PostMapping("/borrow")
    public String confirmBorrow(Authentication authentication,
                                @RequestParam("deviceId") String deviceId,
                                @RequestParam("userCode") String userCode,
                                RedirectAttributes redirectAttributes) {
        try {
            BorrowTicket ticket = borrowService.borrowDevice(deviceId, userCode, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã cấp phát " + ticket.getDevice().getDeviceId() + " cho " + ticket.getBorrower().getFullName()
                            + " (" + ticket.getBorrower().getUserCode() + ") lúc "
                            + ticket.getBorrowTime().format(DATE_TIME_FORMAT) + " - Hạn trả "
                            + ticket.getDeadlineTime().format(DATE_TIME_FORMAT) + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/storekeeper/dashboard";
    }

    /**
     * Xác nhận thu hồi thiết bị trả nguyên vẹn tại Phòng trực (UC05, BR-03, BR-04).
     */
    @PostMapping("/return")
    public String confirmReturn(Authentication authentication,
                                @RequestParam("deviceId") String deviceId,
                                RedirectAttributes redirectAttributes) {
        try {
            BorrowService.ReturnResult res = borrowService.returnDeviceHealthy(deviceId, authentication.getName());
            if (res.late()) {
                String lockNote = res.borrowLocked() ? " Tài khoản đã bị khóa quyền mượn 3-Strike!" : "";
                redirectAttributes.addFlashAttribute("warningMessage",
                        "Đã thu hồi " + res.deviceId() + " (trễ " + res.lateMinutes() + " phút). Cộng +1 điểm phạt cho "
                                + res.borrowerCode() + " (" + res.penaltyCount() + "/3)." + lockNote);
            } else {
                redirectAttributes.addFlashAttribute("successMessage",
                        "Đã thu hồi nguyên vẹn thiết bị " + res.deviceId() + " đúng hạn.");
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/storekeeper/dashboard";
    }

    /**
     * Ghi nhận hư hỏng thiết bị luân chuyển ngay khi thu hồi tại quầy (UC06, BR-06).
     */
    @PostMapping("/return-damaged")
    public String confirmDamagedReturn(Authentication authentication,
                                       @RequestParam("deviceId") String deviceId,
                                       @RequestParam("description") String description,
                                       @RequestParam("photo") MultipartFile photo,
                                       RedirectAttributes redirectAttributes) {
        try {
            IncidentTicket incident = incidentService.recordDamagedReturn(
                    deviceId, description, photo, authentication.getName());
            redirectAttributes.addFlashAttribute("warningMessage",
                    "Đã ghi nhận hư hỏng #INC-" + incident.getIncidentId() + " cho " + incident.getDevice().getDeviceId()
                            + ". Thiết bị chuyển sang UnderInspection và đã báo Kỹ thuật viên.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/storekeeper/dashboard";
    }

    /**
     * Báo mất thiết bị luân chuyển khi thu hồi tại quầy (BR-12).
     * Đóng phiếu sang Lost, thiết bị về Lost, khóa quyền mượn người mượn.
     */
    @PostMapping("/borrow/{ticketId}/lost")
    public String confirmBorrowLost(Authentication authentication,
                                    @PathVariable("ticketId") Integer ticketId,
                                    @RequestParam("notes") String notes,
                                    RedirectAttributes redirectAttributes) {
        try {
            borrowService.markBorrowLost(ticketId, notes, authentication.getName());
            redirectAttributes.addFlashAttribute("warningMessage",
                    "Đã báo mất thiết bị qua phiếu #TK-" + ticketId + ". Quyền mượn của người mượn đã bị khóa.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/storekeeper/dashboard";
    }

    /**
     * Hiển thị danh sách tài khoản vi phạm 3-Strike để tiếp nhận giải trình và mở khóa (UC07).
     */
    @GetMapping("/unlock")
    public String unlockPage(Authentication authentication,
                             @RequestParam(value = "keyword", required = false) String keyword,
                             Model model) {
        var penaltyUsers = borrowService.findPenaltyAccounts(keyword);
        List<User> penaltyUsersSafe = penaltyUsers != null ? penaltyUsers : Collections.emptyList();
        var lateTicketsByUser = borrowService.getLateTicketsByUser(penaltyUsersSafe);
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("penaltyUsers", penaltyUsersSafe);
        model.addAttribute("lateTicketsByUser", lateTicketsByUser != null ? lateTicketsByUser : Collections.emptyMap());
        model.addAttribute("keyword", keyword);
        return "storekeeper/unlock";
    }

    /**
     * Mở khóa quyền mượn 3-Strike và đặt lại PenaltyCount = 0 (UC07, BR-04).
     */
    @PostMapping("/unlock/{userId}")
    public String unlockAccount(Authentication authentication,
                                @PathVariable("userId") Integer userId,
                                @RequestParam("reason") String reason,
                                RedirectAttributes redirectAttributes) {
        try {
            borrowService.unlock3StrikeAccount(userId, reason, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã mở khóa quyền mượn và đặt lại PenaltyCount = 0.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/storekeeper/unlock";
    }
}