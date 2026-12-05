package vn.qnu.edu.thietbiqnu.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Cấu hình Spring MVC cho phép truy cập ảnh tải lên qua /uploads/** và đăng ký bộ kiểm tra đổi mật khẩu lần đầu.
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    private final ForcePasswordChangeInterceptor forcePasswordChangeInterceptor;

    /**
     * Ánh xạ URL /uploads/** tới thư mục lưu trữ file vật lý trên máy chủ.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadPath.toUri().toString());
    }

    /**
     * Đăng ký interceptor kiểm tra MustChangePassword cho các đường dẫn nghiệp vụ.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(forcePasswordChangeInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/logout", "/change-password", "/css/**", "/js/**", "/images/**", "/uploads/**", "/error/**");
    }
}
