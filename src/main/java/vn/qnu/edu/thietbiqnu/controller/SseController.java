package vn.qnu.edu.thietbiqnu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.service.SseService;

/**
 * Controller mở luồng Server-Sent Events (/sse/events) đồng bộ Dashboard thời gian thực (NFR-01.3).
 */
@RestController
@RequiredArgsConstructor
public class SseController {

    private final SseService sseService;
    private final UserRepository userRepository;

    @GetMapping(value = "/sse/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamEvents(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Chưa đăng nhập, không thể mở kết nối SSE.");
        }
        User user = userRepository.findByUserCode(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản đang mở kết nối SSE."));
        return sseService.subscribe(user.getUserCode(), user.getEmail());
    }
}
