package vn.qnu.edu.thietbiqnu.controller;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;
import vn.qnu.edu.thietbiqnu.service.InventoryService;

/**
 * Controller Kiểm kê thiết bị cuối kỳ theo phòng học bằng quét mã QR (UC08, BR-12).
 */
@Controller
@RequestMapping("/storekeeper/inventory")
@RequiredArgsConstructor
public class StorekeeperInventoryController {

    private final AuthService authService;
    private final ConfigService configService;
    private final InventoryService inventoryService;

    public record ReconcileRequest(Integer roomId, List<String> codes) {
    }

    @GetMapping
    public String inventoryPage(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("rooms", configService.findAllRooms());
        return "storekeeper/inventory";
    }

    /**
     * Đối chiếu danh sách mã QR đã quét với sổ cái phòng học thành 03 nhóm: Khớp, Thiếu, Sai vị trí phòng.
     */
    @PostMapping("/reconcile")
    @ResponseBody
    public ResponseEntity<?> reconcile(@RequestBody ReconcileRequest request) {
        try {
            if (request == null || request.roomId() == null) {
                throw new IllegalArgumentException("Vui lòng chọn phòng học cần kiểm kê.");
            }
            return ResponseEntity.ok(inventoryService.reconcileRoomInventory(request.roomId(), request.codes()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    /**
     * Lưu kết quả đối soát kiểm kê phòng học vào bảng AuditLogs (UC08).
     */
    @PostMapping("/save")
    public String saveAudit(Authentication authentication,
                            @RequestParam("roomId") Integer roomId,
                            @RequestParam(value = "codesText", required = false) String codesText,
                            RedirectAttributes redirectAttributes) {
        try {
            List<String> codes = codesText == null || codesText.isBlank()
                    ? List.of()
                    : Arrays.stream(codesText.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            InventoryService.InventoryResult res = inventoryService.saveInventoryAudit(
                    roomId, codes, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã lưu kết quả kiểm kê phòng " + res.roomName() + " vào AuditLogs (Khớp: "
                            + res.matched().size() + ", Thiếu: " + res.missing().size()
                            + ", Sai phòng: " + res.wrongRoom().size() + ").");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/storekeeper/inventory";
    }
}
