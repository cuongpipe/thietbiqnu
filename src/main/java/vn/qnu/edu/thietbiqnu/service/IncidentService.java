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
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.util.Iterator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
@Slf4j
@RequiredArgsConstructor
public class IncidentService {

    private static final List<String> OPEN_TICKET_STATUSES = List.of("Borrowing", "Overdue");
    static final long MAX_IMAGE_PIXELS = 25_000_000L;
    private static final Set<String> ALLOWED_IMAGE_EXTS = Set.of(".jpg", ".jpeg", ".png", ".gif");
    private static final Set<String> ALLOWED_IMAGE_MIMES = Set.of("image/jpeg", "image/png", "image/gif");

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

    record SavedImage(String webPath, Path diskPath) {
    }

    @Transactional(readOnly = true)
    public List<IncidentTicket> findAllIncidents() {
        return incidentTicketRepository.findAllWithDetails();
    }

    @Transactional(readOnly = true)
    public List<IncidentTicket> findIncidentsReportedBy(Integer reporterId) {
        return incidentTicketRepository.findByReporterId(reporterId, PageRequest.of(0, 20));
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
        if (device.isDisposed()) {
            throw new IllegalArgumentException("Thiết bị đã ngừng sử dụng (Disposed).");
        }
        if (!device.getCategory().isFixed()) {
            throw new IllegalArgumentException(
                    "Thiết bị luân chuyển bị hỏng vui lòng mang trực tiếp ra Phòng trực báo cho Cán bộ quản lý thiết bị.");
        }
        if (!device.isReady()) {
            throw new IllegalArgumentException(
                    "Thiết bị hiện ở trạng thái '" + device.getStatus() + "', không thể gửi thêm báo hỏng mới.");
        }

        boolean hasPendingOrProcessing = incidentTicketRepository.existsPendingOrProcessingByDeviceId(deviceId);
        if (hasPendingOrProcessing) {
            throw new IllegalArgumentException(
                    "Thiết bị " + deviceId + " đã có phiếu sự cố Chờ xử lý hoặc Đang xử lý, không thể tạo phiếu mới.");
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
        sendIncidentAlertAfterCommit(saved, savedImg.diskPath(), "Báo hỏng tại chỗ");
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
        Integer ticketId = borrowTicketRepository.findOpenTicketIdByDeviceId(deviceId, OPEN_TICKET_STATUSES)
                .orElseThrow(() -> new IllegalArgumentException("Thiết bị " + deviceId + " không có phiếu mượn đang mở."));
        BorrowTicket borrowTicket = borrowTicketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu mượn #" + ticketId));

        // Khóa người mượn trước khi sửa đổi: thứ tự khóa device → ticket → user
        User borrower = userRepository.findByIdForUpdate(borrowTicket.getBorrower().getUserId())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy người mượn."));

        SavedImage savedImg = validateAndSavePhoto(photo);
        User storekeeper = userRepository.findByUserCode(storekeeperCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản Cán bộ quản lý thiết bị."));

        boolean isLate = "Overdue".equalsIgnoreCase(borrowTicket.getStatus())
                || now.isAfter(borrowTicket.getDeadlineTime());
        long lateMinutes = isLate ? Math.max(1, ChronoUnit.MINUTES.between(borrowTicket.getDeadlineTime(), now)) : 0;

        borrowTicket.setReturnTime(now);
        borrowTicket.setStatus("InspectionRequired");
        borrowTicket.setNotes(isLate
                ? "Ghi nhận hư hỏng khi thu hồi (trả trễ " + lateMinutes + " phút)."
                : "Ghi nhận hư hỏng khi thu hồi.");
        borrowTicketRepository.save(borrowTicket);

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
        sendIncidentAlertAfterCommit(savedIncident, savedImg.diskPath(), "Ghi nhận hư hỏng lúc thu hồi");
        return savedIncident;
    }

    private void sendIncidentAlertAfterCommit(IncidentTicket ticket, Path imagePath, String sourceLabel) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                telegramService.sendIncidentAlert(ticket, imagePath, sourceLabel);
            }
        });
    }

    /**
     * Kỹ thuật viên nhận xử lý phiếu sự cố: chuyển từ Pending sang Processing và gán TechnicianId (UC10).
     * Chỉ có thể nhận khi phiếu đang ở trạng thái Pending.
     */
    @Transactional
    public void takeOverIncident(Integer incidentId, String technicianCode) {
        IncidentTicket ticket = incidentTicketRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sự cố #INC-" + incidentId));
        if (!"Pending".equalsIgnoreCase(ticket.getStatus())) {
            throw new IllegalArgumentException("Phiếu sự cố #INC-" + incidentId + " không ở trạng thái Chờ xử lý, không thể nhận.");
        }

        User technician = userRepository.findByUserCode(technicianCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản Kỹ thuật viên."));

        ticket.setStatus("Processing");
        ticket.setTechnician(technician);
        incidentTicketRepository.save(ticket);

        auditLogRepository.save(new AuditLog(
                technician,
                "NHAN_XU_LY_SU_CO",
                "Kỹ thuật viên nhận xử lý phiếu #INC-" + incidentId + " (" + ticket.getDevice().getDeviceId() + ")."
        ));

        sseService.broadcast("incident-update", Map.of(
                "incidentId", incidentId,
                "deviceId", ticket.getDevice().getDeviceId(),
                "status", "Processing"
        ));
    }

    /**
     * Kỹ thuật viên cập nhật kết quả kiểm tra & xử lý sự cố: Resolved (về Ready) hoặc Maintenance (chờ Admin UC11) (UC10, FR-09).
     * Chỉ kỹ thuật viên đã nhận phiếu (Processing) mới được cập nhật kết quả Resolved/Maintenance.
     */
    @Transactional
    public void resolveIncident(Integer incidentId, String outcome, String resolutionNote, String technicianCode,
                                MultipartFile resolutionPhoto) {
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

        IncidentTicket ticket = incidentTicketRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sự cố #INC-" + incidentId));
        if (!"Processing".equalsIgnoreCase(ticket.getStatus())) {
            throw new IllegalArgumentException("Phiếu sự cố #INC-" + incidentId + " chưa được Kỹ thuật viên nhận xử lý (Phải ở trạng thái Đang xử lý).");
        }
        if (ticket.getTechnician() == null || !ticket.getTechnician().getUserCode().equalsIgnoreCase(technicianCode)) {
            throw new IllegalArgumentException("Chỉ Kỹ thuật viên đã nhận phiếu sự cố #INC-" + incidentId + " mới được cập nhật kết quả xử lý.");
        }

        User technician = ticket.getTechnician();
        Device device = deviceRepository.findByIdForUpdate(ticket.getDevice().getDeviceId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy thiết bị: " + ticket.getDevice().getDeviceId()));

        String resolvedImagePath = null;
        if (resolutionPhoto != null && !resolutionPhoto.isEmpty()) {
            SavedImage savedImg = validateAndSavePhoto(resolutionPhoto);
            resolvedImagePath = savedImg.webPath();
        }

        ticket.setStatus(normalizedOutcome);
        ticket.setResolutionNote(cleanResolutionNote);
        ticket.setResolvedTime(LocalDateTime.now(clock));
        if (resolvedImagePath != null) {
            ticket.setResolvedImagePath(resolvedImagePath);
        }
        incidentTicketRepository.save(ticket);

        device.setStatus("Resolved".equals(normalizedOutcome) ? "Ready" : "Maintenance");
        if ("Resolved".equals(normalizedOutcome)) {
            boolean hasOpenBorrow = borrowTicketRepository.existsByDevice_DeviceIdAndStatusIn(
                    device.getDeviceId(), List.of("Borrowing", "Overdue"));
            if (hasOpenBorrow) {
                throw new IllegalStateException(
                        "Thiết bị " + device.getDeviceId() + " đang có phiếu mượn chưa đóng, không thể khôi phục về Sẵn sàng.");
            }
        }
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

    /**
     * Người dùng thu hồi phiếu sự cố đã báo của mình: Pending → Cancelled, thiết bị về Ready (nếu đang UnderInspection),
     * ghi AuditLog và phát SSE. Không áp dụng cho phiếu do Cán bộ quản lý thiết bị tạo (UC02).
     */
    @Transactional
    public void withdrawIncident(Integer incidentId, String userCode) {
        IncidentTicket ticket = incidentTicketRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sự cố #INC-" + incidentId));
        if (!"Pending".equalsIgnoreCase(ticket.getStatus())) {
            throw new IllegalArgumentException("Chỉ có thể thu hồi phiếu sự cố đang ở trạng thái Chờ xử lý (Pending).");
        }
        if (ticket.getReporter() == null || !ticket.getReporter().getUserCode().equalsIgnoreCase(userCode)) {
            throw new IllegalArgumentException("Chỉ người đã báo sự cố mới được thu hồi phiếu #INC-" + incidentId + ".");
        }

        Device device = deviceRepository.findByIdForUpdate(ticket.getDevice().getDeviceId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy thiết bị: " + ticket.getDevice().getDeviceId()));

        ticket.setStatus("Cancelled");
        incidentTicketRepository.save(ticket);

        if ("UnderInspection".equalsIgnoreCase(device.getStatus())) {
            boolean otherPendingOrProcessing = incidentTicketRepository.existsOtherPendingOrProcessingByDeviceId(
                    incidentId, device.getDeviceId());
            if (!otherPendingOrProcessing) {
                device.setStatus("Ready");
                deviceRepository.save(device);
            }
        }

        User reporter = ticket.getReporter();
        auditLogRepository.save(new AuditLog(
                reporter,
                "THU_HOI_BAO_HONG",
                "Người dùng thu hồi phiếu báo hỏng #INC-" + incidentId + " (" + device.getDeviceId() + ")."
        ));

        sseService.broadcast("incident-update", Map.of(
                "incidentId", incidentId,
                "deviceId", device.getDeviceId(),
                "status", "Cancelled",
                "deviceStatus", device.getStatus()
        ));
    }

    /**
     * Admin trả phiếu sự cố đang Processing về Pending (xóa kỹ thuật viên gán) khi kỹ thuật viên bị khóa
     * hoặc đổi vai trò, làm phiếu kẹt. Bắt buộc nhập lý do, ghi AuditLog và phát SSE (UC10).
     */
    @Transactional
    public void returnIncidentToPending(Integer incidentId, String adminCode, String reason) {
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập lý do trả phiếu về Chờ xử lý.");
        }
        if (cleanReason.length() > 500) {
            throw new IllegalArgumentException("Lý do không được vượt quá 500 ký tự.");
        }

        IncidentTicket ticket = incidentTicketRepository.findByIdForUpdate(incidentId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu sự cố #INC-" + incidentId));
        if (!"Processing".equalsIgnoreCase(ticket.getStatus())) {
            throw new IllegalArgumentException(
                    "Chỉ có thể trả phiếu sự cố ở trạng thái Đang xử lý (Processing) về Chờ xử lý (Pending).");
        }

        User admin = userRepository.findByUserCode(adminCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản Admin."));

        String previousTechnician = ticket.getTechnician() != null
                ? ticket.getTechnician().getUserCode()
                : "chưa có";
        String deviceId = ticket.getDevice().getDeviceId();

        ticket.setStatus("Pending");
        ticket.setTechnician(null);
        ticket.setAdminReviewNote(cleanReason);
        incidentTicketRepository.save(ticket);

        auditLogRepository.save(new AuditLog(
                admin,
                "TRA_PHEU_VE_CHO_XU_LY",
                "Admin trả phiếu #INC-" + incidentId + " (" + deviceId + ") từ Processing về Pending. KTV trước đó: "
                        + previousTechnician + ". Lý do: " + cleanReason
        ));

        sseService.broadcast("incident-update", Map.of(
                "incidentId", incidentId,
                "deviceId", deviceId,
                "status", "Pending",
                "previousTechnician", previousTechnician
        ));
    }

    private String validateDescription(String description) {
        String clean = description == null ? "" : description.trim();
        if (clean.length() < 10) {
            throw new IllegalArgumentException("Mô tả chi tiết lỗi phải có từ 10 ký tự trở lên.");
        }
        if (clean.length() > 500) {
            throw new IllegalArgumentException("Mô tả chi tiết lỗi không được vượt quá 500 ký tự.");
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
            throw new IllegalArgumentException("Định dạng tệp không hợp lệ. Hệ thống chỉ chấp nhận ảnh JPG, PNG hoặc GIF.");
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
            throw new IllegalArgumentException("Phần mở rộng tệp ảnh không được hỗ trợ (.jpg, .jpeg, .png, .gif).");
        }

        try {
            byte[] bytes = photo.getBytes();

            // Kiem tra kich thước anh qua ImageReader metadata truoc khi decode toan bo de tranh OutOfMemoryError
            try (ImageInputStream iis = ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(iis);
                if (readers.hasNext()) {
                    ImageReader reader = readers.next();
                    try {
                        reader.setInput(iis, true, true);
                        int width = reader.getWidth(0);
                        int height = reader.getHeight(0);
                        if (width > 0 && height > 0) {
                            long totalPixels = (long) width * (long) height;
                            if (totalPixels > MAX_IMAGE_PIXELS) {
                                throw new IllegalArgumentException(
                                        "Kích thước ảnh quá lớn (" + width + "x" + height
                                                + ", " + totalPixels + " pixel). Giới hạn cho phép là "
                                                + MAX_IMAGE_PIXELS + " pixel.");
                            }
                        }
                    } finally {
                        reader.dispose();
                    }
                }
            }

            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            boolean isValidImage = image != null && image.getWidth() > 0 && image.getHeight() > 0;

            if (!isValidImage) {
                throw new IllegalArgumentException("Tệp tải lên bị lỗi hoặc không phải dữ liệu hình ảnh hợp lệ.");
            }

            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(uploadPath);
            String savedFilename = UUID.randomUUID() + ext;
            Path target = uploadPath.resolve(savedFilename);
            Files.write(target, bytes);

            // Dang ky xoa file neu transaction rollback (bao ca loi xay ra truoc khi luu IncidentTicket).
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == TransactionSynchronization.STATUS_ROLLED_BACK) {
                        try {
                            Files.deleteIfExists(target);
                        } catch (IOException ex) {
                            log.warn("Khong the xoa file anh khi rollback: {}", target, ex);
                        }
                    }
                }
            });

            return new SavedImage("/uploads/" + savedFilename, target);
        } catch (IOException e) {
            throw new IllegalStateException("Không thể đọc hoặc lưu tệp ảnh minh chứng.", e);
        }
    }
}