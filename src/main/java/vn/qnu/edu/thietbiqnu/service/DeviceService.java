package vn.qnu.edu.thietbiqnu.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ tra cứu ẩn danh thiết bị (UC01), quản lý kho thiết bị (UC09) và ngừng sử dụng xóa mềm (UC11).
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final CategoryRepository categoryRepository;
    private final RoomRepository roomRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final IncidentTicketRepository incidentTicketRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final QrCodeService qrCodeService;
    private final SseService sseService;
    private final TelegramService telegramService;

    /**
     * Tra cứu danh sách thiết bị đang hoạt động cho Sinh viên/Giảng viên, tự động ẩn thiết bị Disposed (UC01, BR-14).
     */
    @Transactional(readOnly = true)
    public List<Device> findActiveDevicesForLookup(Integer roomId) {
        if (roomId != null) {
            return deviceRepository.findActiveByRoomIdWithDetails(roomId);
        }
        return deviceRepository.findAllActiveWithDetails();
    }

    /**
     * Tra cứu chi tiết một thiết bị qua mã QR hoặc mã nhập tay, chặn hiển thị thiết bị Disposed (UC01, BR-14).
     */
    @Transactional(readOnly = true)
    public Device findActiveDeviceForLookup(String rawCode) {
        String deviceId = qrCodeService.extractDeviceId(rawCode);
        if (deviceId.isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy thiết bị hợp lệ trong danh mục quản lý.");
        }
        return deviceRepository.findActiveByIdWithDetails(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị hợp lệ trong danh mục quản lý."));
    }

    /**
     * Lấy danh sách thiết bị quản lý cho Cán bộ quản lý thiết bị và Admin, hỗ trợ lọc theo phòng, nhóm và trạng thái (UC09).
     */
    @Transactional(readOnly = true)
    public List<Device> findAllDevices(Integer roomId, String groupType, String status) {
        return deviceRepository.findAllWithDetails(roomId, groupType, status);
    }

    /**
     * Lấy thông tin chi tiết một thiết bị theo mã định danh.
     */
    @Transactional(readOnly = true)
    public Device getDeviceById(String deviceId) {
        return deviceRepository.findByIdWithDetails(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
    }

    /**
     * Lấy danh sách thiết bị đang hoạt động để xuất lưới tem QR PDF (UC09, BR-13).
     */
    @Transactional(readOnly = true)
    public List<Device> findDevicesForQrPdf(List<String> deviceIds) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return deviceRepository.findAllActiveWithDetails();
        }
        return deviceRepository.findByIdsWithDetails(deviceIds);
    }

    /**
     * Thêm mới thiết bị với trạng thái khởi tạo Ready và mã định danh QR duy nhất (UC09, FR-08.1).
     */
    @Transactional
    public void createDevice(String deviceId, String deviceName, Integer categoryId,
                             Integer roomId, String specifications, String actorUserCode) {
        String cleanId = deviceId == null ? "" : deviceId.trim().toUpperCase();
        String cleanName = deviceName == null ? "" : deviceName.trim();
        if (cleanId.isEmpty() || cleanName.isEmpty()) {
            throw new IllegalArgumentException("Mã thiết bị và Tên thiết bị không được để trống.");
        }
        if (deviceRepository.existsById(cleanId)) {
            throw new IllegalArgumentException("Mã thiết bị '" + cleanId + "' đã tồn tại trong hệ thống.");
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Loại thiết bị không hợp lệ."));
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Phòng học không hợp lệ."));

        Device device = new Device();
        device.setDeviceId(cleanId);
        device.setDeviceName(cleanName);
        device.setSpecifications(specifications == null ? null : specifications.trim());
        device.setQrCodePath(cleanId);
        device.setStatus("Ready");
        device.setCategory(category);
        device.setRoom(room);
        deviceRepository.save(device);

        User actor = userRepository.findByUserCode(actorUserCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                actor,
                "THEM_THIET_BI",
                "Thêm mới thiết bị " + cleanId + " (" + cleanName + ") tại phòng " + room.getRoomName()
        ));

        sseService.broadcast("device-update", Map.of(
                "action", "CREATED",
                "deviceId", device.getDeviceId(),
                "status", device.getStatus()
        ));
    }

    /**
     * Cập nhật thông tin cấu hình và phòng học gắn cố định cho thiết bị (UC09).
     */
    @Transactional
    public void updateDevice(String deviceId, String deviceName, Integer categoryId,
                             Integer roomId, String specifications, String actorUserCode) {
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        if (device.isDisposed()) {
            throw new IllegalArgumentException("Thiết bị đã ngừng sử dụng (Disposed), không thể chỉnh sửa.");
        }
        boolean locationOrCategoryChanged =
                !device.getCategory().getCategoryId().equals(categoryId)
                        || !device.getRoom().getRoomId().equals(roomId);
        if (locationOrCategoryChanged
                && ("InUse".equalsIgnoreCase(device.getStatus())
                        || "UnderInspection".equalsIgnoreCase(device.getStatus()))) {
            throw new IllegalArgumentException(
                    "Không thể thay đổi nhóm quản lý hoặc phòng học khi thiết bị đang được mượn hoặc kiểm tra.");
        }

        String cleanName = deviceName == null ? "" : deviceName.trim();
        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Tên thiết bị không được để trống.");
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Loại thiết bị không hợp lệ."));
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Phòng học không hợp lệ."));

        device.setDeviceName(cleanName);
        device.setCategory(category);
        device.setRoom(room);
        device.setSpecifications(specifications == null ? null : specifications.trim());
        deviceRepository.save(device);

        User actor = userRepository.findByUserCode(actorUserCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                actor,
                "CAP_NHAT_THIET_BI",
                "Cập nhật thông tin thiết bị " + device.getDeviceId() + " (Phòng " + room.getRoomName() + ")."
        ));

        sseService.broadcast("device-update", Map.of(
                "action", "UPDATED",
                "deviceId", device.getDeviceId(),
                "status", device.getStatus()
        ));
    }

    /**
     * Xác nhận ngừng sử dụng thiết bị theo cơ chế xóa mềm Disposed (chỉ dành cho Admin - UC11, BR-08).
     * Yêu cầu thiết bị phải đang ở trạng thái Cần thay thế (Maintenance) và không còn phiếu mượn mở.
     */
    @Transactional
    public void disposeDevice(String deviceId, String reason, String adminUserCode) {
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        if (!"Maintenance".equalsIgnoreCase(device.getStatus())) {
            throw new IllegalArgumentException("Chỉ được ngừng sử dụng thiết bị đã được Kỹ thuật viên xác nhận Cần thay thế (Maintenance).");
        }
        boolean hasOpenBorrow = borrowTicketRepository.existsByDevice_DeviceIdAndStatusIn(
                deviceId, List.of("Borrowing", "Overdue"));
        if (hasOpenBorrow) {
            throw new IllegalArgumentException("Thiết bị đang có phiếu mượn chưa đóng, không thể ngừng sử dụng.");
        }
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập lý do ngừng sử dụng thiết bị.");
        }

        device.setStatus("Disposed");
        deviceRepository.save(device);

        User admin = userRepository.findByUserCode(adminUserCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                admin,
                "NGUNG_SU_DUNG_THIET_BI",
                "Admin xác nhận ngừng sử dụng (Disposed) thiết bị " + deviceId + ". Lý do: " + cleanReason
        ));

        sseService.broadcast("device-update", Map.of(
                "action", "DISPOSED",
                "deviceId", device.getDeviceId(),
                "status", device.getStatus()
        ));
    }

    /**
     * Admin từ chối đề xuất ngừng sử dụng: đưa thiết bị từ Maintenance về UnderInspection và mở lại/tạo phiếu Pending cho KTV.
     */
    @Transactional
    public void rejectDisposeAndReinspect(String deviceId, String reason, String adminUserCode) {
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        if (!"Maintenance".equalsIgnoreCase(device.getStatus())) {
            throw new IllegalArgumentException("Chỉ có thể từ chối đề xuất đối với thiết bị đang ở trạng thái Maintenance.");
        }
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập lý do từ chối / yêu cầu sửa chữa lại.");
        }
        if (cleanReason.length() > 500) {
            throw new IllegalArgumentException("Lý do yêu cầu sửa chữa lại không được vượt quá 500 ký tự.");
        }

        IncidentTicket reopened = incidentTicketRepository.findFirstByDevice_DeviceIdOrderByReportTimeDesc(deviceId)
                .orElse(null);
        if (reopened == null) {
            throw new IllegalArgumentException(
                    "Không thể yêu cầu kiểm tra lại vì thiết bị chưa có phiếu sự cố lưu ảnh minh chứng.");
        }

        device.setStatus("UnderInspection");
        deviceRepository.save(device);

        User admin = userRepository.findByUserCode(adminUserCode).orElse(null);
        reopened.setStatus("Pending");
        reopened.setTechnician(null);
        reopened.setResolvedTime(null);
        reopened.setAdminReviewNote(cleanReason);
        incidentTicketRepository.save(reopened);

        auditLogRepository.save(new AuditLog(
                admin,
                "TU_CHOI_NGUNG_SU_DUNG",
                "Admin từ chối ngừng sử dụng thiết bị " + deviceId + ", chuyển về UnderInspection. Lý do: " + cleanReason
        ));
        sseService.broadcast("incident-update", Map.of("deviceId", deviceId, "status", "Pending"));
        telegramService.sendReinspectionAlert(
                reopened,
                admin == null ? adminUserCode : admin.getFullName(),
                adminUserCode,
                cleanReason
        );
    }

    /**
     * Thiết bị bị mất được tìm lại: chuyển trạng thái từ Lost về Ready để tiếp tục cấp phát (BR-12).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void findDeviceLost(String deviceId, String notes, String actorUserCode) {
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        if (!device.isLost()) {
            throw new IllegalArgumentException(
                    "Chỉ có thể tìm lại thiết bị đang ở trạng thái Lost, thiết bị '" + deviceId
                            + "' hiện ở trạng thái '" + device.getStatus() + "'.");
        }
        String cleanNotes = notes == null ? "" : notes.trim();
        if (cleanNotes.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập ghi chú khi thiết bị được tìm lại.");
        }

        // Lấy phiếu Lost mới nhất và khóa người mượn TRƯỚC khi thay đổi thiết bị
        // (thứ tự khóa: device → user, tránh deadlock với các tác nghiệp khóa device → ticket → user)
        Optional<BorrowTicket> lostTicket = borrowTicketRepository.findFirstLostByDeviceId(deviceId);
        User borrower = null;
        if (lostTicket.isPresent()) {
            borrower = userRepository.findByIdForUpdate(lostTicket.get().getBorrower().getUserId())
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy người mượn."));
        }

        device.setStatus("Ready");
        deviceRepository.save(device);

        // Đã tìm lại nên gỡ khóa quyền mượn của người mượn (nếu bị khóa do báo mất).
        // Chỉ tự động mở khóa nếu người dùng KHÔNG đang bị khóa do 3-Strike (penaltyCount < 3)
        // VÀ không còn thiết bị Lost nào khác chưa giải quyết.
        StringBuilder auditDetails = new StringBuilder(
                "Tìm lại thiết bị bị mất " + deviceId + " (Phòng " + device.getRoom().getRoomName()
                        + "), chuyển về Sẵn sàng (Ready). Ghi chú: " + cleanNotes
        );
        if (lostTicket.isPresent() && borrower != null) {
            var ticket = lostTicket.get();
            if (borrower.isBorrowLocked()) {
                boolean hasOtherLost = borrowTicketRepository.existsOtherByBorrower_UserIdAndStatusInAndTicketIdNot(
                        borrower.getUserId(), List.of("Lost"), ticket.getTicketId());
                if (borrower.getPenaltyCount() < 3 && !hasOtherLost) {
                    borrower.setBorrowLocked(false);
                    userRepository.save(borrower);
                    auditDetails.append(" Đã mở khóa quyền mượn của người mượn ");
                    auditDetails.append(borrower.getUserCode());
                } else if (borrower.getPenaltyCount() >= 3) {
                    auditDetails.append(" Giữ nguyên khóa 3-Strike do còn đủ điểm phạt trả trễ (penaltyCount=");
                    auditDetails.append(borrower.getPenaltyCount()).append(").");
                } else {
                    auditDetails.append(" Giữ nguyên khóa quyền mượn của ");
                    auditDetails.append(borrower.getUserCode());
                }
            }
        }

        User actor = userRepository.findByUserCode(actorUserCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                actor,
                "TIM_LAI_THIET_BI_MAT",
                auditDetails.toString()
        ));
        sseService.broadcast("device-update", Map.of(
                "action", "FOUND_LOST",
                "deviceId", device.getDeviceId(),
                "status", device.getStatus()
        ));
    }

    /**
     * Xác nhận ngừng sử dụng thiết bị bị mất: chuyển từ Lost sang Disposed (Admin hoặc Cán bộ trực kho - BR-12).
     * Ghi số biên bản/biên lai thu tiền bồi thường vào notes.
     */
    @Transactional
    public void disposeLostDevice(String deviceId, String notes, String actorUserCode) {
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));
        if (!device.isLost()) {
            throw new IllegalArgumentException(
                    "Chỉ có thể ngừng sử dụng thiết bị ở trạng thái Lost, thiết bị '" + deviceId
                            + "' hiện ở trạng thái '" + device.getStatus() + "'.");
        }
        String cleanNotes = notes == null ? "" : notes.trim();
        if (cleanNotes.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập số biên bản/biên lai thu tiền bồi thường.");
        }

        device.setStatus("Disposed");
        deviceRepository.save(device);

        User actor = userRepository.findByUserCode(actorUserCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                actor,
                "NGUNG_SU_DUNG_THIET_BI",
                "Xác nhận ngừng sử dụng (Disposed) thiết bị bị mất " + deviceId
                        + ". Số biên bản/biên lai: " + cleanNotes
        ));
        sseService.broadcast("device-update", Map.of(
                "action", "DISPOSED_LOST",
                "deviceId", device.getDeviceId(),
                "status", device.getStatus()
        ));
    }
}