package vn.qnu.edu.thietbiqnu.controller;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;
import vn.qnu.edu.thietbiqnu.service.DeviceService;
import vn.qnu.edu.thietbiqnu.service.QrCodeService;

/**
 * UC09 & UC11: quản lý thiết bị, xuất tem QR PDF và ngừng sử dụng (Disposed).
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class DeviceAdminController {

    private final AuthService authService;
    private final DeviceService deviceService;
    private final ConfigService configService;
    private final QrCodeService qrCodeService;
    private final AuditLogRepository auditLogRepository;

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

    private String deviceActionRedirect(String returnTo) {
        return "redirect:" + ("/admin/incidents".equals(returnTo) ? "/admin/incidents" : "/admin/devices");
    }
}
