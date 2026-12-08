package vn.qnu.edu.thietbiqnu.service;

import java.io.IOException;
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

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    /**
     * Đăng ký kết nối SSE mới cho trình duyệt của Admin, Cán bộ kho hoặc Kỹ thuật viên.
     */
    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(30 * 60 * 1000L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(ex -> emitters.remove(emitter));
        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("status", "ok")));
        } catch (IOException ex) {
            emitters.remove(emitter);
        }
        return emitter;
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
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name(eventName)
                        .data(payload));
            } catch (Exception ex) {
                emitters.remove(emitter);
            }
        }
    }
}
