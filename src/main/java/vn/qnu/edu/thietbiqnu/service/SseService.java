package vn.qnu.edu.thietbiqnu.service;

import java.io.IOException;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
/**
 * Dịch vụ đẩy cập nhật trạng thái thiết bị và sự cố theo thời gian thực qua Server-Sent Events (NFR-01.3).
 */
@Service
public class SseService {

    private final List<Connection> connections = new CopyOnWriteArrayList<>();

    private record Connection(SseEmitter emitter, String userCode, String email) {
        private boolean belongsTo(String requestedUserCode, String requestedEmail) {
            return matches(userCode, requestedUserCode) || matches(email, requestedEmail);
        }

        private static boolean matches(String actual, String requested) {
            return actual != null && requested != null
                    && actual.trim().toLowerCase(Locale.ROOT).equals(requested.trim().toLowerCase(Locale.ROOT));
        }
    }

    /**
     * Đăng ký kết nối SSE mới và gắn danh tính tài khoản để có thể chủ động thu hồi kết nối.
     */
    public SseEmitter subscribe(String userCode, String email) {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        Connection connection = new Connection(emitter, userCode, email);
        connections.add(connection);
        emitter.onCompletion(() -> connections.remove(connection));
        emitter.onTimeout(() -> connections.remove(connection));
        emitter.onError(ex -> connections.remove(connection));
        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("status", "ok")));
        } catch (IOException ex) {
            connections.remove(connection);
        }
        return emitter;
    }

    public void closeConnectionsForUser(String userCode, String email) {
        for (Connection connection : connections) {
            if (connection.belongsTo(userCode, email) && connections.remove(connection)) {
                connection.emitter().complete();
            }
        }
    }

    /**
     * Phát sự kiện cập nhật tới toàn bộ các bảng điều khiển đang mở kết nối SSE.
     */
    public void broadcast(String eventName, Object payload) {
        if (TransactionSynchronizationManager.isSynchronizationActive()
                && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchEvent(eventName, payload);
                }
            });
        } else {
            dispatchEvent(eventName, payload);
        }
    }

    private void dispatchEvent(String eventName, Object payload) {
        for (Connection connection : connections) {
            try {
                connection.emitter().send(SseEmitter.event()
                        .name(eventName)
                        .data(payload));
            } catch (Exception ex) {
                connections.remove(connection);
            }
        }
    }
}
