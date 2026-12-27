package vn.qnu.edu.thietbiqnu.controller;

import lombok.RequiredArgsConstructor;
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
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;
import vn.qnu.edu.thietbiqnu.service.DeviceService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;

/**
 * Controller Dashboard Kỹ thuật viên phòng học: tiếp nhận và cập nhật kết quả xử lý sự cố (UC10).
 */
@Controller
@RequestMapping("/technician")
@RequiredArgsConstructor
public class TechnicianController {

    private final AuthService authService;
    private final IncidentService incidentService;
    private final AuditLogRepository auditLogRepository;
    private final DeviceService deviceService;
    private final ConfigService configService;

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("stats", incidentService.getTechnicianStats());
        model.addAttribute("incidents", incidentService.findAllIncidents());
        model.addAttribute("lostHistory", auditLogRepository.findLostRelatedOrderByTimestampDesc(PageRequest.of(0, 20)).getContent());
        return "technician/dashboard";
    }

    /**
     * Danh mục thiết bị đầy đủ cho kỹ thuật viên (xem tra cứu + lịch sử báo mất) (UC10).
     */
    @GetMapping("/devices")
    public String technicianDevices(Authentication authentication,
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
        model.addAttribute("isAdminView", false);
        model.addAttribute("lostHistory", auditLogRepository.findLostRelatedOrderByTimestampDesc(PageRequest.of(0, 20)).getContent());
        model.addAttribute("baseUrl", "/technician/devices");
        return "shared/devices";
    }

    /**
     * Kỹ thuật viên tìm lại thiết bị bị mất (chuyển về Sẵn sàng) (UC10).
     */
    @PostMapping("/devices/{deviceId}/find-lost")
    public String technicianFindLostDevice(Authentication authentication,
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
        return "redirect:/technician/devices";
    }

    /**
     * Kỹ thuật viên xác nhận ngừng sử dụng thiết bị bị mất (Disposed) (UC10).
     */
    @PostMapping("/devices/{deviceId}/dispose-lost")
    public String technicianDisposeLostDevice(Authentication authentication,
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
        return "redirect:/technician/devices";
    }

    /**
     * Cập nhật kết quả kiểm tra sự cố: Resolved (về Ready) hoặc Maintenance (đề xuất Admin ngừng sử dụng UC11).
     * Chỉ KTV đã nhận phiếu (Processing) mới được cập nhật kết quả.
     */
    @PostMapping("/incidents/{incidentId}/resolve")
    public String resolveIncident(Authentication authentication,
                                  @PathVariable("incidentId") Integer incidentId,
@RequestParam("outcome") String outcome,
                                   @RequestParam(value = "resolutionNote", required = false) String resolutionNote,
                                   @RequestParam(value = "resolutionPhoto", required = false) MultipartFile resolutionPhoto,
                                   RedirectAttributes redirectAttributes) {
        try {
            incidentService.resolveIncident(incidentId, outcome, resolutionNote, authentication.getName(), resolutionPhoto);
            String label = "Resolved".equalsIgnoreCase(outcome)
                    ? "Đã khắc phục và khôi phục thiết bị về Ready."
                    : "Đã chuyển thiết bị sang Cần thay thế (Maintenance) để đề xuất Admin xem xét.";
            redirectAttributes.addFlashAttribute("successMessage", "Phiếu #INC-" + incidentId + ": " + label);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/technician/dashboard";
    }

    /**
     * Kỹ thuật viên nhận xử lý phiếu sự cố: chuyển từ Pending sang Processing và gán TechnicianId (UC10).
     */
    @PostMapping("/incidents/{incidentId}/take-over")
    public String takeOverIncident(Authentication authentication,
                                   @PathVariable("incidentId") Integer incidentId,
                                   RedirectAttributes redirectAttributes) {
        try {
            incidentService.takeOverIncident(incidentId, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã nhận xử lý phiếu sự cố #INC-" + incidentId + ".");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/technician/dashboard";
    }
}
