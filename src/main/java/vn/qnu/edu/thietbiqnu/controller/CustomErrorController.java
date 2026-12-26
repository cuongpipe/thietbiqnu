package vn.qnu.edu.thietbiqnu.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Controller
public class CustomErrorController {

    @RequestMapping(value = "/error", method = {RequestMethod.GET, RequestMethod.POST})
    public String handleError(HttpServletRequest request, HttpServletResponse response, Model model) {
        int statusCode = resolveStatusCode(request, response);

        String path = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI) != null
                ? request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI).toString()
                : request.getRequestURI();

        String backUrl = path.startsWith("/admin/") ? "/admin/users"
                : path.startsWith("/storekeeper/") ? "/storekeeper/dashboard"
                : path.startsWith("/technician/") ? "/technician/dashboard"
                : "/user/dashboard";

        response.setStatus(statusCode);
        model.addAttribute("status", statusCode);
        model.addAttribute("backUrl", backUrl);

        switch (statusCode) {
            case HttpServletResponse.SC_BAD_REQUEST:
                model.addAttribute("errorMessage", "Yêu cầu không hợp lệ. Vui lòng kiểm tra lại dữ liệu.");
                return "error/400";
            case HttpServletResponse.SC_FORBIDDEN:
                model.addAttribute("homeUrl", backUrl);
                return "error/403";
            case HttpServletResponse.SC_NOT_FOUND:
                model.addAttribute("errorMessage", "Trang bạn đang truy cập không tồn tại trong hệ thống.");
                return "error/404";
            case HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE:
                model.addAttribute("maxUploadSize", "10 MB");
                model.addAttribute("errorMessage", "Kích thước ảnh vượt quá giới hạn tối đa 10 MB.");
                return "error/upload-too-large";
            default:
                if (statusCode >= HttpServletResponse.SC_INTERNAL_SERVER_ERROR) {
                    model.addAttribute("errorMessage", "Hệ thống đang gặp sự cố không mong muốn. Vui lòng thử lại sau hoặc liên hệ Ban quản lý.");
                    return "error/500";
                }
                model.addAttribute("errorMessage", "Yêu cầu không hợp lệ. Vui lòng kiểm tra lại dữ liệu.");
                return "error/400";
        }
    }

    private int resolveStatusCode(HttpServletRequest request, HttpServletResponse response) {
        int statusCode = HttpServletResponse.SC_NOT_FOUND;
        try {
            Object statusObj = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
            if (statusObj != null) {
                statusCode = Integer.parseInt(statusObj.toString());
            } else {
                statusCode = response.getStatus();
                if (statusCode < HttpServletResponse.SC_BAD_REQUEST) {
                    statusCode = HttpServletResponse.SC_NOT_FOUND;
                }
            }
        } catch (Exception ignored) {
            statusCode = HttpServletResponse.SC_NOT_FOUND;
        }

        Object exception = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        if (exception instanceof NoResourceFoundException || exception instanceof NoHandlerFoundException) {
            statusCode = HttpServletResponse.SC_NOT_FOUND;
        } else if (exception instanceof AccessDeniedException) {
            statusCode = HttpServletResponse.SC_FORBIDDEN;
        }
        return statusCode;
    }
}
