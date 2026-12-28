package vn.qnu.edu.thietbiqnu.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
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

/**
 * Dịch vụ Trợ lý AI Chatbot tra cứu cấu hình thiết bị và gợi ý phòng học trống theo dữ liệu thực tế MySQL qua Groq Cloud API (UC03, NFR-01.3).
 */
@Service
@Slf4j
public class GroqAiService {

    private static final String BUSY_MESSAGE =
            "Trợ lý AI hiện đang bận, vui lòng thử lại sau hoặc tra cứu thủ công";
    private static final int MAX_HTTP_TIMEOUT_MS = 4500;
    private static final int CONNECT_TIMEOUT_MS = 1500;
    private static final int MAX_QUESTION_LENGTH = 500;
    private static final int AI_RATE_LIMIT_PER_MINUTE = 5;

    private final RoomRepository roomRepository;
    private final DeviceRepository deviceRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final ShiftConfigRepository shiftConfigRepository;
    private final Clock clock;
    private final TransactionTemplate readTransaction;
    private final RestClient restClient;
    private final ConcurrentHashMap<String, List<LocalDateTime>> aiRequestTimes = new ConcurrentHashMap<>();

    @Value("${app.groq.api-key:}")
    private String apiKey;

    @Value("${app.groq.model:llama-3.3-70b-versatile}")
    private String model;

    public GroqAiService(RoomRepository roomRepository,
                         DeviceRepository deviceRepository,
                         BorrowTicketRepository borrowTicketRepository,
                         ShiftConfigRepository shiftConfigRepository,
                         Clock clock,
                         PlatformTransactionManager transactionManager,
                         @Value("${app.groq.timeout-ms:5000}") int timeoutMs) {
        this.roomRepository = roomRepository;
        this.deviceRepository = deviceRepository;
        this.borrowTicketRepository = borrowTicketRepository;
        this.shiftConfigRepository = shiftConfigRepository;
        this.clock = clock;
        this.readTransaction = new TransactionTemplate(transactionManager);
        this.readTransaction.setReadOnly(true);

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
    public String askAssistant(String question, String userCode) {
        String cleanQuestion = question == null ? "" : question.trim();
        if (cleanQuestion.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập câu hỏi cho Trợ lý AI.");
        }

        if (cleanQuestion.length() > MAX_QUESTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Câu hỏi quá dài (" + cleanQuestion.length() + " ky tu). Gioi han toi da la "
                            + MAX_QUESTION_LENGTH + " ky tu.");
        }

        if (!checkAiRateLimit(userCode)) {
            throw new IllegalArgumentException(
                    "Da vuot gioi han 5 yeu cau/phuong cho Tro ly AI. Vui long thu lai sau mot phut.");
        }

        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Chua cau hinh GROQ_API_KEY, bo qua goi Groq Cloud API.");
            return "Tro ly AI chua duoc cau hinh khoa API (GROQ_API_KEY). Ban co the tra truc tiep danh sach thiet bi va phong hoc o muc Tra cuu.";
        }

        String context = readTransaction.execute(status -> buildRealtimeDatabaseContext());
        String systemPrompt = "Bạn là Trợ lý AI Quản lý Thiết bị Phòng học Trường Đại học Quy Nhơn (QNU). "
                + "Chỉ trả lời ngắn gọn, chính xác bằng tiếng Việt dựa trên nội quy và dữ liệu thực tế dưới đây. "
                + "Tuyệt đối không bịa thêm thiết bị hay phòng học ngoài dữ liệu cung cấp.\n\n"
                + buildSystemPolicyPrompt() + "\n"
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
     * Kiểm tra giới hạn 5 yêu cầu/phút mỗi tài khoản. Trả về false nếu vượt giới hạn.
     * Không gọi Groq API khi vượt giới hạn.
     */
    private boolean checkAiRateLimit(String userCode) {
        String key = userCode == null ? "anonymous" : userCode.trim();
        LocalDateTime now = LocalDateTime.now(clock);
        aiRequestTimes.merge(key,
                new java.util.ArrayList<>(List.of(now)),
                (existing, added) -> {
                    List<LocalDateTime> merged = new java.util.ArrayList<>(existing);
                    merged.addAll(added);
                    LocalDateTime cutoff = now.minusMinutes(1);
                    merged.removeIf(t -> t.isBefore(cutoff) || t.isEqual(cutoff));
                    return merged;
                });
        List<LocalDateTime> times = aiRequestTimes.get(key);
        if (times == null) {
            return true;
        }
        long countInLastMinute = times.stream()
                .filter(t -> !t.isBefore(now.minusMinutes(1)))
                .count();
        return countInLastMinute <= AI_RATE_LIMIT_PER_MINUTE;
    }

    /**
     * Cung cấp nội quy nghiệp vụ mượn/trả theo ca, cơ chế khóa 3-Strike và quy trình báo hỏng cho Trợ lý AI.
     */
    private String buildSystemPolicyPrompt() {
        return """
                NỘI QUY QUẢN LÝ & MƯỢN TRẢ THIẾT BỊ QNU:
                1. Quy định mượn/trả theo ca học:
                   - Người dùng xuất trình mã QR cá nhân tại Phòng trực để Cán bộ quản lý thiết bị quét cho mượn thiết bị luân chuyển.
                   - Hạn trả là thời điểm kết thúc ca học đã đăng ký; hệ thống không áp dụng thời gian ân hạn. Trả sau hạn dù 1 phút vẫn bị tính là trả quá hạn.
                2. Quy tắc khóa tự động 3-Strike:
                   - Mỗi lần trả thiết bị quá hạn sẽ cộng 01 điểm vi phạm (penaltyCount).
                   - Khi tích lũy đủ 3/3 vi phạm, tài khoản tự động bị khóa quyền mượn thiết bị (IsBorrowLocked).
                   - Để mở khóa, người dùng cần đến trực tiếp Phòng trực để Cán bộ quản lý thiết bị kiểm tra lịch sử và thực hiện mở khóa.
                3. Quy trình báo hỏng thiết bị:
                    - Thiết bị Cố định tại phòng học (máy chiếu, TV, PC Lab...) đang ở trạng thái Sẵn sàng: người dùng mở tab "Báo hỏng tại chỗ" hoặc quét QR thiết bị, nhập mô tả lỗi (tối thiểu 10 ký tự) và bắt buộc chụp ảnh hiện trường trực tiếp từ camera sau.
                   - Thiết bị Luân chuyển (micro, remote, cáp tín hiệu...): không gửi phiếu online, người dùng mang trực tiếp thiết bị ra Phòng trực để Cán bộ quản lý thiết bị tiếp nhận và chuyển Kỹ thuật viên kiểm tra.
                """;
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
                    .append(" | Nhóm ").append(d.getCategory().isFixed() ? "Cố định" : "Luân chuyển")
                    .append(" | Trạng thái: ").append(d.getStatus())
                    .append(" | Cấu hình: ").append(d.getSpecifications() != null ? d.getSpecifications() : "N/A")
                    .append("\n");
        }
        return sb.toString();
    }
}