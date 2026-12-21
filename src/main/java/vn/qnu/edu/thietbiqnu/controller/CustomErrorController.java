package vn.qnu.edu.thietbiqnu.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/**
 * Thay thế Whitelabel Error Page, đảm bảo các lỗi HTTP 413 (upload quá 10 MB)
 * và các lỗi trước Controller luôn hiển thị giao diện thân thiện, không lộ stack trace.
 */
@Controller
public class CustomErrorController {

    @RequestMapping(value = "/error", method = {RequestMethod.GET, RequestMethod.POST})
    public String handleError(HttpServletRequest request, HttpServletResponse response, Model model) {
        Object statusObj = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object uriObj = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        int statusCode = statusObj != null ? Integer.parseInt(statusObj.toString()) : response.getStatus();
        String path = uriObj != null ? uriObj.toString() : request.getRequestURI();

        String backUrl = path.startsWith("/admin/") ? "/admin/users"
                : path.startsWith("/storekeeper/") ? "/storekeeper/dashboard"
                : "/user/dashboard";

        Object exObj = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        String exText = exObj != null ? exObj.toString() : "";

        // Bắt mọi trường hợp upload quá dung lượng (dù ở tầng Tomcat hay Spring)
        if (statusCode == HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE
                || exText.contains("MaxUploadSizeExceededException")
                || exText.contains("FileSizeLimitExceededException")
                || exText.contains("SizeLimitExceededException")) {
            response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
            model.addAttribute("backUrl", backUrl);
            model.addAttribute("maxUploadSize", "10 MB");
            model.addAttribute("errorMessage", "Kích thước ảnh vượt quá giới hạn tối đa 10 MB.");
            return "error/upload-too-large";
        }

        if (statusCode == HttpServletResponse.SC_FORBIDDEN) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            model.addAttribute("homeUrl", backUrl);
            return "error/403";
        }

        // Mặc định trả về trang thân thiện, tuyệt đối không lộ stack trace
        model.addAttribute("backUrl", backUrl);
        model.addAttribute("maxUploadSize", "10 MB");
        model.addAttribute("errorMessage", "Không thể xử lý yêu cầu (mã lỗi " + statusCode + "). Vui lòng kiểm tra lại dữ liệu.");
        return "error/upload-too-large";
    }
}