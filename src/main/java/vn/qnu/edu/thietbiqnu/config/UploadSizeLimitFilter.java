package vn.qnu.edu.thietbiqnu.config;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Chặn sớm lỗi upload file vượt quá 10 MB trước khi CsrfFilter đọc multipart body
 * (tránh lỗi FileSizeLimitExceededException rơi ra Whitelabel Error Page).
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UploadSizeLimitFilter extends OncePerRequestFilter {

    private static final long MAX_MULTIPART_BYTES = 10L * 1024L * 1024L; // 10 MB

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String contentType = request.getContentType();
        boolean isMultipart = contentType != null && contentType.toLowerCase().startsWith("multipart/");
        if ("POST".equalsIgnoreCase(request.getMethod()) && isMultipart) {
            long contentLength = request.getContentLengthLong();
            // Nếu tổng request > 10 MB + 256 KB header/form field thì chặn ngay bằng HTTP 413 thân thiện
            if (contentLength > MAX_MULTIPART_BYTES + 262_144L) {
                String path = request.getRequestURI();
                String backUrl = path.startsWith("/admin/") ? "/admin/users"
                        : path.startsWith("/storekeeper/") ? "/storekeeper/dashboard"
                        : "/user/dashboard";

                response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
                response.setContentType("text/html; charset=UTF-8");
                response.getWriter().write("""
                        <!DOCTYPE html>
                        <html lang="vi">
                        <head>
                          <meta charset="UTF-8">
                          <meta name="viewport" content="width=device-width, initial-scale=1.0">
                          <title>Tệp quá lớn (HTTP 413)</title>
                          <style>
                            body { font-family: system-ui, -apple-system, sans-serif; background: #fff; color: #111; margin: 0; padding: 48px 20px; }
                            .box { max-width: 520px; margin: 0 auto; border: 1px solid #d1d5db; padding: 32px; }
                            h1 { font-size: 20px; margin: 0 0 12px; color: #0f172a; }
                            p { font-size: 14px; line-height: 1.6; margin: 0 0 24px; color: #374151; }
                            a { display: inline-block; padding: 10px 18px; background: #0f172a; color: #fff; text-decoration: none; font-size: 14px; }
                          </style>
                        </head>
                        <body>
                          <div class="box">
                            <h1>HTTP 413 — Tệp tải lên vượt quá giới hạn</h1>
                            <p>Kích thước ảnh vượt quá giới hạn tối đa 10 MB. Vui lòng chọn ảnh có dung lượng nhỏ hơn 10 MB và thử lại.</p>
                            <a href="%s">Quay lại</a>
                          </div>
                        </body>
                        </html>
                        """.formatted(backUrl));
                response.getWriter().flush();
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}