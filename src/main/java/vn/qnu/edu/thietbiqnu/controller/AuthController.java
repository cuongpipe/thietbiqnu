package vn.qnu.edu.thietbiqnu.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.service.AuthService;

/**
 * Controller xử lý đăng nhập, điều hướng trang chủ theo vai trò, đổi mật khẩu và trang lỗi 403 (UC15).
 */
@Controller
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final ObjectProvider<ClientRegistrationRepository> clientRegistrationRepository;

    /**
     * Điều hướng trang gốc về đúng dashboard theo vai trò hiện tại.
     */
    @GetMapping("/")
    public String home(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return "redirect:/login";
        }
        User user = authService.getByUserCode(authentication.getName());
        return "redirect:" + authService.getLandingUrl(user);
    }

    /**
     * Hiển thị trang đăng nhập (tự chuyển về dashboard nếu người dùng đã đăng nhập).
     */
    @GetMapping("/login")
    public String loginPage(Authentication authentication, Model model) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            User user = authService.getByUserCode(authentication.getName());
            return "redirect:" + authService.getLandingUrl(user);
        }
        model.addAttribute("googleLoginEnabled", clientRegistrationRepository.getIfAvailable() != null);
        return "auth/login";
    }

    /**
     * Hiển thị biểu mẫu đổi mật khẩu (bắt buộc ở lần đăng nhập đầu tiên hoặc chủ động sau đăng nhập).
     */
    @GetMapping("/change-password")
    public String changePasswordPage(Authentication authentication,
                                     @RequestParam(value = "firstLogin", required = false) String firstLogin,
                                     Model model) {
        User user = authService.getByUserCode(authentication.getName());
        model.addAttribute("currentUser", user);
        model.addAttribute("isFirstLogin", firstLogin != null || user.isMustChangePassword());
        return "auth/change-password";
    }

    /**
     * Xử lý yêu cầu đổi mật khẩu, bắt buộc đối chiếu mật khẩu cũ (FR-13.2).
     */
    @PostMapping("/change-password")
    public String processChangePassword(Authentication authentication,
                                        @RequestParam("currentPassword") String currentPassword,
                                        @RequestParam("newPassword") String newPassword,
                                        @RequestParam("confirmPassword") String confirmPassword,
                                        Model model) {
        User user = authService.getByUserCode(authentication.getName());
        try {
            authService.changePassword(user.getUserCode(), currentPassword, newPassword, confirmPassword);
            return "redirect:" + authService.getLandingUrl(user) + "?passwordChanged";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("currentUser", user);
            model.addAttribute("isFirstLogin", user.isMustChangePassword());
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/change-password";
        }
    }

    /**
     * Trả về mã lỗi HTTP 403 và giao diện thông báo từ chối truy cập khi vượt quyền RBAC (NFR-03.1).
     */
    @RequestMapping(value = "/error/403", method = {RequestMethod.GET, RequestMethod.POST})
    public String accessDenied(HttpServletResponse response, Authentication authentication, Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        model.addAttribute("status", HttpServletResponse.SC_FORBIDDEN);
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            User user = authService.getByUserCode(authentication.getName());
            model.addAttribute("currentUser", user);
            model.addAttribute("homeUrl", authService.getLandingUrl(user));
        } else {
            model.addAttribute("homeUrl", "/login");
        }
        return "error/403";
    }


    @RequestMapping(value = "/error/upload-too-large", method = {RequestMethod.GET, RequestMethod.POST})
    public String uploadTooLarge(HttpServletRequest request, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        model.addAttribute("status", HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        model.addAttribute("backUrl", request.getAttribute("backUrl") != null ? request.getAttribute("backUrl") : "/user/dashboard");
        model.addAttribute("maxUploadSize", "10 MB");
        model.addAttribute("errorMessage", "Kích thước ảnh vượt quá giới hạn tối đa 10 MB.");
        return "error/upload-too-large";
    }
}