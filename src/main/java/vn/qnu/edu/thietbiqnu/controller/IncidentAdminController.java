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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.ImageRetentionService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;

/**
 * UC10: quản lý phiếu sự cố và giữ ảnh sự cố.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class IncidentAdminController {

    private final AuthService authService;
    private final IncidentService incidentService;
    private final ImageRetentionService imageRetentionService;

    @GetMapping("/incidents")
    public String incidentsPage(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("incidents", incidentService.findAllIncidents());
        return "admin/incidents";
    }

    @PostMapping("/incidents/{incidentId}/return-to-pending")
    public String returnIncidentToPending(Authentication authentication,
                                          @PathVariable Integer incidentId,
                                          @RequestParam String reason,
                                          RedirectAttributes redirectAttributes) {
        String currentUserCode = authentication.getName();
        try {
            incidentService.returnIncidentToPending(incidentId, currentUserCode, reason);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã trả phiếu #INC-" + incidentId + " về Chờ xử lý.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/incidents";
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
}