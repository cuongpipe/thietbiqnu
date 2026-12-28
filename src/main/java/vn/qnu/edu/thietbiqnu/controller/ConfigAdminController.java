package vn.qnu.edu.thietbiqnu.controller;

import java.time.LocalTime;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;

/**
 * UC13: cấu hình ca học, phòng học và loại thiết bị.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class ConfigAdminController {

    private final AuthService authService;
    private final ConfigService configService;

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
}