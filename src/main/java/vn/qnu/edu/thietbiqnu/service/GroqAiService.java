package vn.qnu.edu.thietbiqnu.service;

import java.time.Clock;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import java.time.LocalDate;
import  java.time.LocalDateTime;
import  java.util.HashSet;
import  java.util.Optional;
/**
 * Dịch vụ Trợ lý AI Chatbot tra cứu cấu hình thiết bị và gợi ý phòng học trống theo dữ liệu thực tế MySQL qua Groq Cloud API (UC03, NFR-01.4).
 */
@Service
@Slf4j
public class GroqAiService {

    private static final String BUSY_MESSAGE =
            "Trợ lý AI hiện đang bận, vui lòng thử lại sau hoặc tra cứu thủ công";
    private static final int MAX_HTTP_TIMEOUT_MS = 4500;
    private static final int CONNECT_TIMEOUT_MS = 1500;

    private final RoomRepository roomRepository;
    private final DeviceRepository deviceRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final ShiftConfigRepository shiftConfigRepository;
    private final Clock clock;
    private final RestClient restClient;

    @Value("${app.groq.api-key:}")
    private String apiKey;

    @Value("${app.groq.model:llama-3.3-70b-versatile}")
    private String model;

    public GroqAiService(RoomRepository roomRepository,
                         DeviceRepository deviceRepository,
                         BorrowTicketRepository borrowTicketRepository,
                         ShiftConfigRepository shiftConfigRepository,
                         Clock clock,
                         @Value("${app.groq.timeout-ms:5000}") int timeoutMs) {
        this.roomRepository = roomRepository;
        this.deviceRepository = deviceRepository;
        this.borrowTicketRepository = borrowTicketRepository;
        this.shiftConfigRepository = shiftConfigRepository;
        this.clock = clock;

        int boundedTimeoutMs = Math.max(1, Math.min(timeoutMs, MAX_HTTP_TIMEOUT_MS));
        int connectTimeoutMs = Math.min(CONNECT_TIMEOUT_MS, boundedTimeoutMs);
        int readTimeoutMs = Math.max(1, boundedTimeoutMs - connectTimeoutMs);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeoutMs);
        factory.setReadTimeout(readTimeoutMs);
        this.restClient = RestClient.builder()
                .baseUrl("https://api.groq.com/openai/v1")
                .requestFactory(factory)
                .build();
    }

    /**
     * Truy vấn dữ liệu thực tế từ CSDL (ẩn thông tin người mượn theo BR-14) và gọi Groq Cloud API giải đáp ngôn ngữ tự nhiên (UC03).
     */
    @Transactional(readOnly = true)
    public String askAssistant(String question) {
        String cleanQuestion = question == null ? "" : question.trim();
        if (cleanQuestion.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập câu hỏi cho Trợ lý AI.");
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Chưa cấu hình GROQ_API_KEY, bỏ qua gọi Groq Cloud API.");
            return "Trợ lý AI chưa được cấu hình khóa API (GROQ_API_KEY). Bạn có thể tra cứu trực tiếp danh sách thiết bị và phòng học ở mục Tra cứu.";
        }

        String context = buildRealtimeDatabaseContext();
        String systemPrompt = "Bạn là Trợ lý AI Quản lý Thiết bị Phòng học Trường Đại học Quy Nhơn (QNU). "
                + "Chỉ trả lời ngắn gọn, chính xác bằng tiếng Việt dựa trên dữ liệu thực tế dưới đây. "
                + "Tuyệt đối không bịa thêm thiết bị hay phòng học ngoài dữ liệu cung cấp.\n\n"
                + context;

        Map<String, Object> payload = Map.of(
                "model", model,
                "temperature", 0.2,
                "max_tokens", 512,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", cleanQuestion)
                )
        );

        try {
            Map<?, ?> response = restClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            if (response != null && response.get("choices") instanceof List<?> choices && !choices.isEmpty()) {
                Object first = choices.get(0);
                if (first instanceof Map<?, ?> choiceMap
                        && choiceMap.get("message") instanceof Map<?, ?> msgMap
                        && msgMap.get("content") != null) {
                    return msgMap.get("content").toString().trim();
                }
            }
            return BUSY_MESSAGE;
        } catch (RestClientException ex) {
            log.error("Lỗi kết nối hoặc quá thời gian chờ Groq Cloud API: {}", ex.getMessage());
            return BUSY_MESSAGE;
        }
    }

    /**
     * Đóng gói ngữ cảnh thời gian thực từ Rooms, Devices (trừ Disposed) và BorrowTickets (ẩn danh tính người mượn).
     */
        public String buildRealtimeDatabaseContext() {
                LocalDate today = LocalDate.now(clock);
                LocalTime nowTime = LocalTime.now(clock);
                Optional<ShiftConfig> currentShiftOpt = shiftConfigRepository.findAllByOrderByStartTimeAsc().stream()
                        .filter(s -> s.isWithinShift(nowTime))
                        .findFirst();

                String shiftInfo = currentShiftOpt
                        .map(s -> s.getShiftName() + " (" + s.getStartTime() + " - " + s.getEndTime() + ")")
                        .orElse("Ngoài khung giờ ca học");

                List<Room> rooms = roomRepository.findAllByOrderByRoomNameAsc();
                List<Device> activeDevices = deviceRepository.findAllActiveWithDetails();
                List<BorrowTicket> openTickets = borrowTicketRepository.findAllOpenWithDetails();

                Set<Integer> currentlyBusyRoomIds = openTickets.stream()
                        .map(t -> t.getRoom().getRoomId())
                        .collect(Collectors.toSet());

                Set<Integer> usedInCurrentShiftRoomIds;
                if (currentShiftOpt.isPresent()) {
                LocalDateTime startOfDay = today.atStartOfDay();
                LocalDateTime endOfDay = today.plusDays(1).atStartOfDay();
                usedInCurrentShiftRoomIds = new HashSet<>(
                        borrowTicketRepository.findRoomIdsUsedInShift(
                                currentShiftOpt.get().getShiftId(), startOfDay, endOfDay));
                } else {
                usedInCurrentShiftRoomIds = currentlyBusyRoomIds;
                }

                String untouchedRooms = rooms.stream()
                        .filter(r -> !"Kho trực".equalsIgnoreCase(r.getRoomType()))
                        .filter(r -> !usedInCurrentShiftRoomIds.contains(r.getRoomId()))
                        .map(r -> r.getRoomName() + " (" + r.getBuilding() + ", " + r.getRoomType() + ")")
                        .collect(Collectors.joining("; "));

                String returnedRoomsInShift = rooms.stream()
                        .filter(r -> !"Kho trực".equalsIgnoreCase(r.getRoomType()))
                        .filter(r -> usedInCurrentShiftRoomIds.contains(r.getRoomId())
                                && !currentlyBusyRoomIds.contains(r.getRoomId()))
                        .map(r -> r.getRoomName() + " (" + r.getBuilding() + ")")
                        .collect(Collectors.joining("; "));

                StringBuilder sb = new StringBuilder();
                sb.append("Ca học hiện tại: ").append(shiftInfo).append("\n");
                sb.append("Phòng học trống (chưa phát sinh lượt mượn nào trong ca hiện tại): ")
                        .append(untouchedRooms.isEmpty() ? "Không có phòng trống" : untouchedRooms).append("\n");
                if (!returnedRoomsInShift.isEmpty()) {
                sb.append("Phòng đã có lượt mượn trong ca nhưng hiện đã trả hết thiết bị: ")
                        .append(returnedRoomsInShift).append("\n");
                }
                sb.append("Danh sách thiết bị hiện có (đã ẩn thiết bị Disposed và ẩn người mượn):\n");
                for (Device d : activeDevices) {
                sb.append("- ").append(d.getDeviceId())
                        .append(" | ").append(d.getDeviceName())
                        .append(" | Phòng ").append(d.getRoom().getRoomName())
                        .append(" | Nhóm ").append("FIXED".equalsIgnoreCase(d.getCategory().getGroupType()) ? "Cố định" : "Luân chuyển")
                        .append(" | Trạng thái: ").append(d.getStatus())
                        .append(" | Cấu hình: ").append(d.getSpecifications() != null ? d.getSpecifications() : "N/A")
                        .append("\n");
                }
                return sb.toString();
        }
}
