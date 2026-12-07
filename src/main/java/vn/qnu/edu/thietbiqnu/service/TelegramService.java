package vn.qnu.edu.thietbiqnu.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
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

    private final RestClient restClient = RestClient.create();

    @Value("${app.telegram.bot-token:}")
    private String botToken;

    @Value("${app.telegram.chat-id:}")
    private String chatId;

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
                "CANH BAO SU CO PHONG HOC (#INC-%d)\n"
                        + "Nguon bao: %s\n"
                        + "Vi tri: Phong %s (%s)\n"
                        + "Thiet bi: %s (%s)\n"
                        + "Nguoi bao: %s (%s)\n"
                        + "Mo ta loi: %s",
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
                "YEU CAU SUA CHUA LAI (#INC-%d)\n"
                        + "Admin: %s (%s)\n"
                        + "Thiet bi: %s (%s)\n"
                        + "Vi tri: Phong %s (%s)\n"
                        + "Ly do yeu cau: %s\n"
                        + "Mo ta su co: %s",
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
