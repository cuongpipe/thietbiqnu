package vn.qnu.edu.thietbiqnu.controller;

import java.util.NoSuchElementException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.NoSuchElementException;

/**
 * Xử lý tập trung các ngoại lệ nghiệp vụ và yêu cầu HTTP, trả về giao diện
 * thân thiện bằng tiếng Việt, tuyệt đối không lộ stack trace.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static String backUrl(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.startsWith("/admin/")) {
            return "/admin/users";
        }
        if (path.startsWith("/storekeeper/")) {
            return "/storekeeper/dashboard";
        }
        if (path.startsWith("/technician/")) {
            return "/technician/dashboard";
        }
        return "/user/dashboard";
    }

    private ModelAndView errorView(HttpServletRequest request, HttpServletResponse response,
                                   HttpStatus status, String viewName, String errorMessage) {
        response.setStatus(status.value());
        ModelAndView modelAndView = new ModelAndView(viewName);
        modelAndView.addObject("backUrl", backUrl(request));
        modelAndView.addObject("status", status.value());
        if (errorMessage != null) {
            modelAndView.addObject("errorMessage", errorMessage);
        }
        return modelAndView;
    }

    @ExceptionHandler({
            MaxUploadSizeExceededException.class,
            MultipartException.class
    })
    public ModelAndView handleMaxUploadSizeExceeded(HttpServletRequest request,
                                                    HttpServletResponse response) {
        ModelAndView modelAndView = errorView(
                request, response, HttpStatus.valueOf(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE),
                "error/upload-too-large", "Kích thước ảnh vượt quá giới hạn tối đa 10 MB.");
        modelAndView.addObject("maxUploadSize", "10 MB");
        return modelAndView;
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ModelAndView handleNoHandlerFound(HttpServletRequest request,
                                             HttpServletResponse response) {
        return errorView(request, response, HttpStatus.NOT_FOUND, "error/404",
                "Trang bạn đang truy cập không tồn tại trong hệ thống.");
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ModelAndView handleNoSuchElement(HttpServletRequest request,
                                            HttpServletResponse response,
                                            NoSuchElementException ex) {
        return errorView(request, response, HttpStatus.NOT_FOUND, "error/404",
                "Không tìm thấy đối tượng yêu cầu.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView handleDataIntegrityViolation(HttpServletRequest request,
                                                     HttpServletResponse response,
                                                     DataIntegrityViolationException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Dữ liệu không hợp lệ hoặc bị trùng lặp. Vui lòng kiểm tra lại.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ModelAndView handleValidation(HttpServletRequest request,
                                         HttpServletResponse response,
                                         MethodArgumentNotValidException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Dữ liệu nhập không hợp lệ. Vui lòng kiểm tra lại các trường đã nhập.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ModelAndView handleMissingParam(HttpServletRequest request,
                                           HttpServletResponse response,
                                           MissingServletRequestParameterException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Thiếu tham số bắt buộc. Vui lòng kiểm tra lại yêu cầu.");
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ModelAndView handleMissingPart(HttpServletRequest request,
                                         HttpServletResponse response,
                                         MissingServletRequestPartException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Vui lòng chụp và đính kèm ảnh minh chứng.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ModelAndView handleMethodNotAllowed(HttpServletRequest request,
                                               HttpServletResponse response,
                                               HttpRequestMethodNotSupportedException ex) {
        String[] methods = ex.getSupportedMethods();
        if (methods != null) {
            response.setHeader("Allow", String.join(", ", methods));
        }
        return errorView(request, response, HttpStatus.METHOD_NOT_ALLOWED, "error/405",
                "Phương thức HTTP không được hỗ trợ cho địa chỉ này.");
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ModelAndView handleTypeMismatch(HttpServletRequest request,
                                           HttpServletResponse response,
                                           TypeMismatchException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Tham số yêu cầu không đúng định dạng. Vui lòng kiểm tra lại.");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ModelAndView handleNotReadable(HttpServletRequest request,
                                          HttpServletResponse response,
                                          HttpMessageNotReadableException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Dữ liệu yêu cầu không hợp lệ hoặc bị hỏng.");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleIllegalArgument(HttpServletRequest request,
                                              HttpServletResponse response,
                                              IllegalArgumentException ex) {
        return errorView(request, response, HttpStatus.BAD_REQUEST, "error/400",
                "Dữ liệu hoặc tham số không hợp lệ. Vui lòng kiểm tra lại.");
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ModelAndView handleNoResourceFound(HttpServletRequest request,
                                              HttpServletResponse response,
                                              org.springframework.web.servlet.resource.NoResourceFoundException ex) {
        return errorView(request, response, HttpStatus.NOT_FOUND, "error/404",
                "Trang bạn đang truy cập không tồn tại trong hệ thống.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ModelAndView handleAccessDenied(HttpServletRequest request,
                                          HttpServletResponse response) {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        ModelAndView mv = new ModelAndView("error/403");
        mv.addObject("homeUrl", backUrl(request));
        mv.addObject("status", HttpStatus.FORBIDDEN.value());
        return mv;
    }

    @ExceptionHandler(Exception.class)
    public ModelAndView handleGeneric(HttpServletRequest request,
                                      HttpServletResponse response,
                                      Exception ex) {
        return errorView(request, response, HttpStatus.INTERNAL_SERVER_ERROR, "error/500",
                "Hệ thống đang gặp sự cố không mong muốn. Vui lòng thử lại sau hoặc liên hệ Ban quản lý.");
    }
}
