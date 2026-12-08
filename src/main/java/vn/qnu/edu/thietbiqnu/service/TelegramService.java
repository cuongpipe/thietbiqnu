package vn.qnu.edu.thietbiqnu.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;

/**
 * Dịch vụ gửi cảnh báo sự cố tức thời kèm ảnh minh chứng tới Group Telegram Kỹ thuật viên qua RestClient (UC02, UC06).
 */
@Service
@Slf4j
public class TelegramService {

    private static final long MAX_PHOTO_BYTES = 10L * 1024 * 1024;
    private static final int CONNECT_TIMEOUT_MS = 2000;
    private static final int READ_TIMEOUT_MS = 4000;

    private final RestClient restClient = createTelegramRestClient();

    @Value("${app.telegram.bot-token:}")
    private String botToken;

    @Value("${app.telegram.chat-id:}")
    private String chatId;

    private static RestClient createTelegramRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT_MS);
        factory.setReadTimeout(READ_TIMEOUT_MS);
        return RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    /**
     * Đẩy tin nhắn cảnh báo kèm ảnh hiện trường tới Group Kỹ thuật viên.
     * Nếu chưa cấu hình Token/ChatId thì chỉ ghi log cảnh báo và bỏ qua để không gián đoạn luồng lưu phiếu.
     */
    public void sendIncidentAlert(IncidentTicket ticket, Path imageFile, String sourceLabel) {
        if (botToken == null || botToken.isBlank() || chatId == null || chatId.isBlank()) {
            log.warn("Chưa cấu hình TELEGRAM_BOT_TOKEN hoặc TELEGRAM_CHAT_ID, bỏ qua gửi cảnh báo Telegram cho phiếu #{}",
                    ticket.getIncidentId());
            return;
        }

        String caption = String.format(
                "CẢNH BÁO SỰ CỐ PHÒNG HỌC (#INC-%d)%n"
                        + "Nguồn báo: %s%n"
                        + "Vị trí: Phòng %s (%s)%n"
                        + "Thiết bị: %s (%s)%n"
                        + "Người báo: %s (%s)%n"
                        + "Mô tả lỗi: %s",
                ticket.getIncidentId(),
                sourceLabel,
                ticket.getDevice().getRoom().getRoomName(),
                ticket.getDevice().getRoom().getBuilding(),
                ticket.getDevice().getDeviceName(),
                ticket.getDevice().getDeviceId(),
                ticket.getReporter().getFullName(),
                ticket.getReporter().getUserCode(),
                ticket.getDescription()
        );

        try {
            long fileSize = Files.exists(imageFile) ? Files.size(imageFile) : 0L;
            boolean useDocument = fileSize > MAX_PHOTO_BYTES;
            String method = useDocument ? "sendDocument" : "sendPhoto";
            String fileField = useDocument ? "document" : "photo";

            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("chat_id", chatId);
            body.add("caption", caption);
            body.add(fileField, new FileSystemResource(imageFile));

            restClient.post()
                    .uri("https://api.telegram.org/bot{token}/{method}", botToken, method)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.error("Không thể gửi cảnh báo Telegram cho phiếu #{}: {}", ticket.getIncidentId(), ex.getMessage());
        }
    }

    public void sendReinspectionAlert(IncidentTicket ticket, String adminName, String adminCode, String reason) {
        if (botToken == null || botToken.isBlank() || chatId == null || chatId.isBlank()) {
            log.warn("Chưa cấu hình TELEGRAM_BOT_TOKEN hoặc TELEGRAM_CHAT_ID, bỏ qua cảnh báo yêu cầu kiểm tra lại phiếu #{}",
                    ticket.getIncidentId());
            return;
        }

        String message = String.format(
                "YÊU CẦU SỬA CHỮA LẠI (#INC-%d)%n"
                        + "Admin: %s (%s)%n"
                        + "Thiết bị: %s (%s)%n"
                        + "Vị trí: Phòng %s (%s)%n"
                        + "Lý do yêu cầu: %s%n"
                        + "Mô tả sự cố: %s",
                ticket.getIncidentId(),
                adminName,
                adminCode,
                ticket.getDevice().getDeviceName(),
                ticket.getDevice().getDeviceId(),
                ticket.getDevice().getRoom().getRoomName(),
                ticket.getDevice().getRoom().getBuilding(),
                reason,
                ticket.getDescription()
        );

        try {
            restClient.post()
                    .uri("https://api.telegram.org/bot{token}/sendMessage", botToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", message))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            log.error("Không thể gửi cảnh báo yêu cầu kiểm tra lại cho phiếu #{}: {}",
                    ticket.getIncidentId(), ex.getMessage());
        }
    }
}