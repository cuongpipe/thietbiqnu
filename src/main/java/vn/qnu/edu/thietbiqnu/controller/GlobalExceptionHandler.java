package vn.qnu.edu.thietbiqnu.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.ModelAndView;

/**
 * Renders user-facing messages for request errors that occur before controller methods run.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler({
        MaxUploadSizeExceededException.class,
        org.springframework.web.multipart.MultipartException.class
    })
    public ModelAndView handleMaxUploadSizeExceeded(HttpServletRequest request,
                                                    HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        String path = request.getRequestURI();
        String backUrl = path.startsWith("/admin/") ? "/admin/users"
                : path.startsWith("/storekeeper/") ? "/storekeeper/dashboard"
                : "/user/dashboard";

        ModelAndView modelAndView = new ModelAndView("error/upload-too-large");
        modelAndView.addObject("backUrl", backUrl);
        modelAndView.addObject("maxUploadSize", "10 MB");
        modelAndView.addObject("errorMessage", "Kích thước ảnh vượt quá giới hạn tối đa 10 MB.");
        return modelAndView;
    }
}
