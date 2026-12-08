package vn.qnu.edu.thietbiqnu.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ tiếp nhận báo hỏng tại chỗ (UC02), ghi nhận hư hỏng lúc thu hồi (UC06) và xử lý sự cố (UC10).
 */
@Service
@RequiredArgsConstructor
public class IncidentService {

    private static final List<String> OPEN_TICKET_STATUSES = List.of("Borrowing", "Overdue");
    private static final Set<String> ALLOWED_IMAGE_EXTS = Set.of(".jpg", ".jpeg", ".png", ".webp");
    private static final Set<String> ALLOWED_IMAGE_MIMES = Set.of("image/jpeg", "image/png", "image/webp");

    private final IncidentTicketRepository incidentTicketRepository;
    private final DeviceRepository deviceRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final QrCodeService qrCodeService;
    private final SseService sseService;
    private final TelegramService telegramService;
    private final Clock clock;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public record TechnicianStats(long pendingCount, long resolvedCount, long maintenanceCount) {
    }

    private record SavedImage(String webPath, Path diskPath) {
    }

    @Transactional(readOnly = true)
    public List<IncidentTicket> findAllIncidents() {
        return incidentTicketRepository.findAllWithDetails();
    }

    @Transactional(readOnly = true)
    public TechnicianStats getTechnicianStats() {
        return new TechnicianStats(
                incidentTicketRepository.countByStatus("Pending"),
                incidentTicketRepository.countByStatus("Resolved"),
                incidentTicketRepository.countByStatus("Maintenance")
        );
    }

    /**
     * Tiếp nhận báo hỏng tại chỗ từ Sinh viên/Giảng viên cho Thiết bị cố định đang Ready (UC02, BR-10).
     */
    @Transactional
    public IncidentTicket reportFixedDeviceIncident(String rawDeviceCode, String description,
                                                    MultipartFile photo, String reporterCode) {
        String cleanDesc = validateDescription(description);
        String deviceId = qrCodeService.extractDeviceId(rawDeviceCode);

        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        if ("Disposed".equalsIgnoreCase(device.getStatus())) {
            throw new IllegalArgumentException("Thiết bị đã ngừng sử dụng (Disposed).");
        }
        if (!"FIXED".equalsIgnoreCase(device.getCategory().getGroupType())) {
            throw new IllegalArgumentException(
                    "Thiết bị luân chuyển bị hỏng vui lòng mang trực tiếp ra Phòng trực báo cho Cán bộ quản lý thiết bị.");
        }
        if (!"Ready".equalsIgnoreCase(device.getStatus())) {
            throw new IllegalArgumentException(
                    "Thiết bị hiện ở trạng thái '" + device.getStatus() + "', không thể gửi thêm báo hỏng mới.");
        }

        SavedImage savedImg = validateAndSavePhoto(photo);
        User reporter = userRepository.findByUserCode(reporterCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản người báo."));

        LocalDateTime now = LocalDateTime.now(clock);
        IncidentTicket ticket = new IncidentTicket();
        ticket.setReporter(reporter);
        ticket.setDevice(device);
        ticket.setDescription(cleanDesc);
        ticket.setImagePath(savedImg.webPath());
        ticket.setReportTime(now);
        ticket.setStatus("Pending");
        IncidentTicket saved = incidentTicketRepository.save(ticket);

        device.setStatus("UnderInspection");
        deviceRepository.save(device);

        auditLogRepository.save(new AuditLog(
                reporter,
                "BAO_HONG",
                "Báo hỏng tại chỗ thiết bị " + deviceId + " (Phòng " + device.getRoom().getRoomName()
                        + ") - Phiếu #INC-" + saved.getIncidentId()
        ));

        sseService.broadcast("incident-update", Map.of(
                "incidentId", saved.getIncidentId(),
                "deviceId", deviceId,
                "status", "Pending"
        ));
        telegramService.sendIncidentAlert(saved, savedImg.diskPath(), "Báo hỏng tại chỗ (UC02)");
        return saved;
    }

    /**
     * Ghi nhận hư hỏng thiết bị luân chuyển khi thu hồi tại Phòng trực theo thời gian thực (UC06, BR-06).
     */
    @Transactional
    public IncidentTicket recordDamagedReturn(String rawDeviceCode, String description,
                                              MultipartFile photo, String storekeeperCode) {
        return recordDamagedReturnAt(rawDeviceCode, description, photo, storekeeperCode, LocalDateTime.now(clock));
    }

    /**
     * Đóng phiếu mượn sang InspectionRequired (chỉ phạt 3-Strike nếu trả trễ mốc chốt ca), cách ly thiết bị và lập phiếu sự cố (BR-06).
     */
    @Transactional
    public IncidentTicket recordDamagedReturnAt(String rawDeviceCode, String description, MultipartFile photo,
                                                String storekeeperCode, LocalDateTime now) {
        String cleanDesc = validateDescription(description);
        String deviceId = qrCodeService.extractDeviceId(rawDeviceCode);

        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        BorrowTicket borrowTicket = borrowTicketRepository.findOpenByDeviceId(deviceId, OPEN_TICKET_STATUSES)
                .orElseThrow(() -> new IllegalArgumentException("Thiết bị " + deviceId + " không có phiếu mượn đang mở."));

        SavedImage savedImg = validateAndSavePhoto(photo);
        User storekeeper = userRepository.findByUserCode(storekeeperCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản Cán bộ kho."));

        boolean isLate = "Overdue".equalsIgnoreCase(borrowTicket.getStatus())
                || now.isAfter(borrowTicket.getDeadlineTime());
        long lateMinutes = isLate ? Math.max(1, ChronoUnit.MINUTES.between(borrowTicket.getDeadlineTime(), now)) : 0;

        borrowTicket.setReturnTime(now);
        borrowTicket.setStatus("InspectionRequired");
        borrowTicket.setNotes(isLate
                ? "Ghi nhận hư hỏng khi thu hồi (trả trễ " + lateMinutes + " phút)."
                : "Ghi nhận hư hỏng khi thu hồi.");
        borrowTicketRepository.save(borrowTicket);

        User borrower = borrowTicket.getBorrower();
        if (isLate) {
            borrower.incrementPenalty();
            userRepository.save(borrower);
        }

        device.setStatus("UnderInspection");
        deviceRepository.save(device);

        IncidentTicket incident = new IncidentTicket();
        incident.setReporter(storekeeper);
        incident.setDevice(device);
        incident.setDescription(cleanDesc);
        incident.setImagePath(savedImg.webPath());
        incident.setReportTime(now);
        incident.setStatus("Pending");
        IncidentTicket savedIncident = incidentTicketRepository.save(incident);

        auditLogRepository.save(new AuditLog(
                storekeeper,
                "GHI_NHAN_HU_HONG",
                "Thu hồi hư hỏng phiếu #" + borrowTicket.getTicketId() + " (" + deviceId + ", người mượn "
                        + borrower.getUserCode() + ") -> Lập phiếu #INC-" + savedIncident.getIncidentId()
                        + (isLate ? " (trả trễ +1 phạt)" : " (không phạt lỗi hỏng thiết bị)")
        ));

        sseService.broadcast("incident-update", Map.of(
                "incidentId", savedIncident.getIncidentId(),
                "deviceId", deviceId,
                "status", "Pending"
        ));
        telegramService.sendIncidentAlert(savedIncident, savedImg.diskPath(), "Ghi nhận hư hỏng lúc thu hồi (UC06)");
        return savedIncident;
    }

    /**
     * Kỹ thuật viên cập nhật kết quả kiểm tra & xử lý sự cố: Resolved (về Ready) hoặc Maintenance (chờ Admin UC11) (UC10, FR-09).
     */
    @Transactional
    public void resolveIncident(Integer incidentId, String outcome, String resolutionNote, String technicianCode) {
        if (!"Resolved".equalsIgnoreCase(outcome) && !"Maintenance".equalsIgnoreCase(outcome)) {
            throw new IllegalArgumentException("Kết quả xử lý chỉ nhận Resolved hoặc Maintenance.");
        }
        String cleanResolutionNote = resolutionNote == null ? "" : resolutionNote.trim();
        if (cleanResolutionNote.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập lý do xử lý trước khi cập nhật phiếu sự cố.");
        }
        if (cleanResolutionNote.length() > 500) {
            throw new IllegalArgumentException("Lý do xử lý không được vượt quá 500 ký tự.");
        }
        String normalizedOutcome = "Resolved".equalsIgnoreCase(outcome) ? "Resolved" : "Maintenance";

        IncidentTicket ticket = incidentTicketRepository.findByIdWithDetails(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sự cố #INC-" + incidentId));
        if (!"Pending".equalsIgnoreCase(ticket.getStatus())) {
            throw new IllegalArgumentException("Phiếu sự cố #INC-" + incidentId + " đã được xử lý trước đó.");
        }

        User technician = userRepository.findByUserCode(technicianCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản Kỹ thuật viên."));
        Device device = deviceRepository.findByIdForUpdate(ticket.getDevice().getDeviceId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy thiết bị: " + ticket.getDevice().getDeviceId()));

        ticket.setStatus(normalizedOutcome);
        ticket.setTechnician(technician);
        ticket.setResolutionNote(cleanResolutionNote);
        ticket.setResolvedTime(LocalDateTime.now(clock));
        incidentTicketRepository.save(ticket);

        device.setStatus("Resolved".equals(normalizedOutcome) ? "Ready" : "Maintenance");
        deviceRepository.save(device);

        auditLogRepository.save(new AuditLog(
                technician,
                "XU_LY_SU_CO",
                "KTV xử lý phiếu #INC-" + incidentId + " (" + device.getDeviceId() + ") -> "
                        + normalizedOutcome + " (Thiết bị -> " + device.getStatus() + "). Lý do xử lý: "
                        + cleanResolutionNote
        ));

        sseService.broadcast("incident-update", Map.of(
                "incidentId", incidentId,
                "deviceId", device.getDeviceId(),
                "status", normalizedOutcome,
                "deviceStatus", device.getStatus()
        ));
    }

    private String validateDescription(String description) {
        String clean = description == null ? "" : description.trim();
        if (clean.length() < 10) {
            throw new IllegalArgumentException("Mô tả chi tiết lỗi phải có từ 10 ký tự trở lên (BR-06, BR-10).");
        }
        return clean;
    }

    /**
     * Kiểm tra định dạng MIME, phần mở rộng và nội dung nhị phân của ảnh minh chứng trước khi lưu (UC02, UC06).
     */
    private SavedImage validateAndSavePhoto(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng đính kèm ảnh chụp minh chứng tình trạng thiết bị.");
        }

        String contentType = photo.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_MIMES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Định dạng tệp không hợp lệ. Hệ thống chỉ chấp nhận ảnh JPG, PNG hoặc WebP.");
        }

        String originalName = photo.getOriginalFilename();
        String ext = "";
        if (originalName != null) {
            int dotIdx = originalName.lastIndexOf('.');
            if (dotIdx >= 0) {
                ext = originalName.substring(dotIdx).toLowerCase(Locale.ROOT);
            }
        }
        if (!ALLOWED_IMAGE_EXTS.contains(ext)) {
            throw new IllegalArgumentException("Phần mở rộng tệp ảnh không được hỗ trợ (.jpg, .jpeg, .png, .webp).");
        }

        try {
            byte[] bytes = photo.getBytes();
            boolean isValidImage;
            if (".webp".equals(ext)) {
                isValidImage = bytes.length >= 12
                        && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                        && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            } else {
                BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
                isValidImage = (image != null && image.getWidth() > 0 && image.getHeight() > 0);
            }

            if (!isValidImage) {
                throw new IllegalArgumentException("Tệp tải lên bị lỗi hoặc không phải dữ liệu hình ảnh hợp lệ.");
            }

            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);
            String savedFilename = UUID.randomUUID() + ext;
            Path target = uploadPath.resolve(savedFilename);
            Files.write(target, bytes);
            return new SavedImage("/uploads/" + savedFilename, target);
        } catch (IOException e) {
            throw new IllegalStateException("Không thể đọc hoặc lưu tệp ảnh minh chứng.", e);
        }
    }
}