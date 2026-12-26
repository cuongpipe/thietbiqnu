package vn.qnu.edu.thietbiqnu.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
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

    @ExceptionHandler({
            MaxUploadSizeExceededException.class,
            MultipartException.class
    })
    public ModelAndView handleMaxUploadSizeExceeded(HttpServletRequest request,
                                                    HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        ModelAndView mv = new ModelAndView("error/upload-too-large");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("maxUploadSize", "10 MB");
        mv.addObject("status", HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
        mv.addObject("errorMessage", "Kích thước ảnh vượt quá giới hạn tối đa 10 MB.");
        return mv;
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    public ModelAndView handleNoHandlerFound(HttpServletRequest request,
                                             HttpServletResponse response) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        ModelAndView mv = new ModelAndView("error/404");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.NOT_FOUND.value());
        mv.addObject("errorMessage", "Trang bạn đang truy cập không tồn tại trong hệ thống.");
        return mv;
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ModelAndView handleNoSuchElement(HttpServletRequest request,
                                            HttpServletResponse response,
                                            NoSuchElementException ex) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        ModelAndView mv = new ModelAndView("error/404");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.NOT_FOUND.value());
        mv.addObject("errorMessage", "Không tìm thấy đối tượng yêu cầu.");
        return mv;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ModelAndView handleDataIntegrityViolation(HttpServletRequest request,
                                                     HttpServletResponse response,
                                                     DataIntegrityViolationException ex) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        ModelAndView mv = new ModelAndView("error/400");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.BAD_REQUEST.value());
        mv.addObject("errorMessage", "Dữ liệu không hợp lệ hoặc bị trùng lặp. Vui lòng kiểm tra lại.");
        return mv;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ModelAndView handleValidation(HttpServletRequest request,
                                         HttpServletResponse response,
                                         MethodArgumentNotValidException ex) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        ModelAndView mv = new ModelAndView("error/400");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.BAD_REQUEST.value());
        mv.addObject("errorMessage", "Dữ liệu nhập không hợp lệ. Vui lòng kiểm tra lại các trường đã nhập.");
        return mv;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ModelAndView handleMissingParam(HttpServletRequest request,
                                           HttpServletResponse response,
                                           MissingServletRequestParameterException ex) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        ModelAndView mv = new ModelAndView("error/400");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.BAD_REQUEST.value());
        mv.addObject("errorMessage", "Thiếu tham số bắt buộc. Vui lòng kiểm tra lại yêu cầu.");
        return mv;
    }

    @ExceptionHandler(TypeMismatchException.class)
    public ModelAndView handleTypeMismatch(HttpServletRequest request,
                                           HttpServletResponse response,
                                           TypeMismatchException ex) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        ModelAndView mv = new ModelAndView("error/400");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.BAD_REQUEST.value());
        mv.addObject("errorMessage", "Tham số yêu cầu không đúng định dạng. Vui lòng kiểm tra lại.");
        return mv;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ModelAndView handleNotReadable(HttpServletRequest request,
                                          HttpServletResponse response,
                                          HttpMessageNotReadableException ex) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        ModelAndView mv = new ModelAndView("error/400");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.BAD_REQUEST.value());
        mv.addObject("errorMessage", "Dữ liệu yêu cầu không hợp lệ hoặc bị hỏng.");
        return mv;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ModelAndView handleIllegalArgument(HttpServletRequest request,
                                              HttpServletResponse response,
                                              IllegalArgumentException ex) {
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        ModelAndView mv = new ModelAndView("error/400");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.BAD_REQUEST.value());
        mv.addObject("errorMessage", "Dữ liệu hoặc tham số không hợp lệ. Vui lòng kiểm tra lại.");
        return mv;
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    public ModelAndView handleNoResourceFound(HttpServletRequest request,
                                              HttpServletResponse response,
                                              org.springframework.web.servlet.resource.NoResourceFoundException ex) {
        response.setStatus(HttpStatus.NOT_FOUND.value());
        ModelAndView mv = new ModelAndView("error/404");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.NOT_FOUND.value());
        mv.addObject("errorMessage", "Trang bạn đang truy cập không tồn tại trong hệ thống.");
        return mv;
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
        response.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        ModelAndView mv = new ModelAndView("error/500");
        mv.addObject("backUrl", backUrl(request));
        mv.addObject("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        mv.addObject("errorMessage", "Hệ thống đang gặp sự cố không mong muốn. Vui lòng thử lại sau hoặc liên hệ Ban quản lý.");
        return mv;
    }
}
