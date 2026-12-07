package vn.qnu.edu.thietbiqnu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.DeviceService;
import vn.qnu.edu.thietbiqnu.service.IncidentService;

/**
 * Controller điều phối trang tổng quan của Ban quản lý (Admin).
 */
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final AuthService authService;
    private final DeviceService deviceService;
    private final IncidentService incidentService;

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Authentication authentication, Model model) {
        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("maintenanceDevices", deviceService.findAllDevices(null, null, "Maintenance"));
        model.addAttribute("incidents", incidentService.findAllIncidents());
        return "admin/dashboard";
    }
}
