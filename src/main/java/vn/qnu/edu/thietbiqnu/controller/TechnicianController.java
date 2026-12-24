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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.service.AuthService;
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

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("stats", incidentService.getTechnicianStats());
        model.addAttribute("incidents", incidentService.findAllIncidents());
        return "technician/dashboard";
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
