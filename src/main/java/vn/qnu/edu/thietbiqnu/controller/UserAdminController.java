package vn.qnu.edu.thietbiqnu.controller;

import lombok.RequiredArgsConstructor;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.UserService;

/**
 * UC12: quản lý người dùng & import danh sách SV/GV.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class UserAdminController {

    private final AuthService authService;
    private final UserService userService;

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
}