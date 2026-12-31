package vn.qnu.edu.thietbiqnu.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ nghiệp vụ mượn - trả thiết bị luân chuyển 2 bước tại Phòng trực, chốt ca tự động và xử lý 3-Strike (UC04, UC05, UC07).
 */
@Service
@RequiredArgsConstructor
public class BorrowService {

    private static final List<String> OPEN_TICKET_STATUSES = List.of("Borrowing", "Overdue");

    private final DeviceRepository deviceRepository;
    private final UserRepository userRepository;
    private final ShiftConfigRepository shiftConfigRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final AuditLogRepository auditLogRepository;
    private final QrCodeService qrCodeService;
    private final SseService sseService;
    private final Clock clock;

    public record StorekeeperStats(long totalRotating, long activeBorrowing, long overdueCount, long locked3StrikeCount) {
    }

    public record DeviceScanInfo(
            String mode,
            String deviceId,
            String deviceName,
            String roomName,
            String status,
            Integer ticketId,
            String borrowerCode,
            String borrowerName,
            LocalDateTime borrowTime,
            LocalDateTime deadlineTime,
            String ticketStatus
    ) {
    }

    public record UserScanInfo(
            String userCode,
            String fullName,
            String userType,
            int penaltyCount,
            boolean borrowLocked,
            boolean adminLocked,
            boolean hasOpenTicket,
            boolean eligible,
            String message
    ) {
    }

    public record ReturnResult(
            Integer ticketId,
            String deviceId,
            String borrowerCode,
            boolean late,
            long lateMinutes,
            int penaltyCount,
            boolean borrowLocked
    ) {
    }

    @Transactional(readOnly = true)
    public StorekeeperStats getDashboardStats() {
        long totalRotating = deviceRepository.countByCategory_GroupTypeAndStatusNot("ROTATING", "Disposed");
        long activeBorrowing = borrowTicketRepository.countByStatus("Borrowing");
        long overdueCount = borrowTicketRepository.countByStatus("Overdue");
        long lockedCount = userRepository.countByBorrowLockedTrue();
        return new StorekeeperStats(totalRotating, activeBorrowing, overdueCount, lockedCount);
    }

    @Transactional(readOnly = true)
    public List<BorrowTicket> getOpenBorrowTickets() {
        return borrowTicketRepository.findAllOpenWithDetails();
    }

    public Map<Integer, Long> getOpenOverdueMinutesByTicket(List<BorrowTicket> tickets) {
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Integer, Long> overdueMinutes = new HashMap<>();
        for (BorrowTicket ticket : tickets) {
            if (ticket.getReturnTime() == null && now.isAfter(ticket.getDeadlineTime())) {
                overdueMinutes.put(ticket.getTicketId(),
                        Math.max(1, ChronoUnit.MINUTES.between(ticket.getDeadlineTime(), now)));
            }
        }
        return Map.copyOf(overdueMinutes);
    }

    @Transactional(readOnly = true)
    public List<BorrowTicket> getUserBorrowHistory(Integer userId) {
        return borrowTicketRepository.findByBorrowerIdWithDetails(userId);
    }

    @Transactional(readOnly = true)
    public Optional<ShiftConfig> findActiveShift(LocalTime time) {
        return shiftConfigRepository.findAllByOrderByStartTimeAsc().stream()
                .filter(s -> s.isWithinShift(time))
                .findFirst();
    }

    /**
     * Quét mã QR thiết bị tại màn hình Phòng trực: tự nhận diện luồng Cấp phát (Ready) hoặc Thu hồi (InUse).
     */
    @Transactional(readOnly = true)
    public DeviceScanInfo inspectDeviceForCounter(String rawCode) {
        String deviceId = qrCodeService.extractDeviceId(rawCode);
        Device device = deviceRepository.findActiveByIdWithDetails(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị hợp lệ: " + deviceId));

        if (!device.getCategory().isRotating()) {
            throw new IllegalArgumentException(
                    "Thiết bị '" + device.getDeviceName() + "' thuộc nhóm Cố định, không cho mượn luân chuyển.");
        }

        if (device.isReady()) {
            return new DeviceScanInfo(
                    "BORROW",
                    device.getDeviceId(),
                    device.getDeviceName(),
                    device.getRoom().getRoomName(),
                    device.getStatus(),
                    null, null, null, null, null, null
            );
        }

        if ("InUse".equalsIgnoreCase(device.getStatus())) {
            BorrowTicket openTicket = borrowTicketRepository.findOpenByDeviceId(deviceId, OPEN_TICKET_STATUSES)
                    .orElseThrow(() -> new IllegalStateException("Thiết bị đang InUse nhưng không tìm thấy phiếu mượn mở."));
            return new DeviceScanInfo(
                    "RETURN",
                    device.getDeviceId(),
                    device.getDeviceName(),
                    device.getRoom().getRoomName(),
                    device.getStatus(),
                    openTicket.getTicketId(),
                    openTicket.getBorrower().getUserCode(),
                    openTicket.getBorrower().getFullName(),
                    openTicket.getBorrowTime(),
                    openTicket.getDeadlineTime(),
                    openTicket.getStatus()
            );
        }

        throw new IllegalArgumentException(
                "Thiết bị hiện ở trạng thái '" + device.getStatus() + "', chưa thể cấp phát hoặc thu hồi.");
    }

    /**
     * Quét mã QR tài khoản: nhận thẳng chuỗi quét là qrToken, tra người dùng qua
     * userRepository.findByQrToken. Không tìm thấy (kể cả quét nhầm QR thiết bị)
     * thông báo ngắn gọn yêu cầu quét lại mã QR người dùng (UC04, BR-04, BR-05).
     */
    @Transactional(readOnly = true)
    public UserScanInfo inspectUserForCounter(String rawCode) {
        String token = rawCode == null ? null : rawCode.trim();
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng quét lại mã QR người dùng");
        }
        User user = userRepository.findByQrToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Vui lòng quét lại mã QR người dùng"));

        boolean hasOpen = borrowTicketRepository.existsByBorrower_UserIdAndStatusIn(
                user.getUserId(), OPEN_TICKET_STATUSES);

        int blockCode = userBorrowBlockCode(user, hasOpen);
        String message;
        boolean eligible;
        if (blockCode == 0) {
            message = "Đủ điều kiện mượn thiết bị.";
            eligible = true;
        } else if (blockCode == 1) {
            message = "Tài khoản đang bị tạm khóa hành chính bởi Ban quản lý.";
            eligible = false;
        } else if (blockCode == 2) {
            message = "Tài khoản đang bị khóa quyền mượn do vi phạm 3-Strike (3/3).";
            eligible = false;
        } else {
            message = "Tài khoản đang giữ 01 phiếu mượn chưa hoàn trả.";
            eligible = false;
        }

        return new UserScanInfo(
                user.getUserCode(),
                user.getFullName(),
                user.getUserType() != null ? user.getUserType() : user.getRole().getRoleName(),
                user.getPenaltyCount(),
                user.isBorrowLocked(),
                user.isAdminLocked(),
                hasOpen,
                eligible,
                message
        );
    }

    /**
     * Mã chặn mượn: 0 = đủ điều kiện, 1 = khóa hành chính, 2 = khóa 3-Strike, 3 = đang giữ phiếu mượn.
     */
    private static int userBorrowBlockCode(User user, boolean hasOpenTicket) {
        if (user.isAdminLocked()) {
            return 1;
        }
        if (user.isBorrowLocked()) {
            return 2;
        }
        if (hasOpenTicket) {
            return 3;
        }
        return 0;
    }

    /**
     * Cấp phát thiết bị luân chuyển tại Phòng trực theo thời gian thực của hệ thống (UC04).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BorrowTicket borrowDevice(String rawDeviceCode, String rawUserCode, String storekeeperCode) {
        return borrowDeviceAt(rawDeviceCode, rawUserCode, storekeeperCode, LocalDateTime.now(clock));
    }

    /**
     * Xử lý nghiệp vụ cấp phát thiết bị tại thời điểm chỉ định: kiểm tra ca học, khóa bi quan chống tranh chấp và tạo phiếu.
     * rawUserCode là mã userCode thuần đã được xác định từ bước quét qrToken người dùng.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BorrowTicket borrowDeviceAt(String rawDeviceCode, String rawUserCode,
                                       String storekeeperCode, LocalDateTime now) {
        ShiftConfig activeShift = findActiveShift(now.toLocalTime())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Hiện không nằm trong khung giờ hoạt động của các ca học."));

        String deviceId = qrCodeService.extractDeviceId(rawDeviceCode);
        String userCode = rawUserCode == null ? null : rawUserCode.trim();
        if (userCode == null || userCode.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng quét lại mã QR người dùng");
        }

        // Khóa bi quan bản ghi thiết bị để đảm bảo chỉ duy nhất 01 phiếu mượn được tạo khi có tranh chấp đồng thời (BR-11)
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));

        if (device.isDisposed()) {
            throw new IllegalArgumentException("Thiết bị đã ngừng sử dụng (Disposed).");
        }
        if (!device.getCategory().isRotating()) {
            throw new IllegalArgumentException("Thiết bị thuộc nhóm Cố định, không thể cấp phát mượn.");
        }
        if (!device.isReady()
                || borrowTicketRepository.existsByDevice_DeviceIdAndStatusIn(deviceId, OPEN_TICKET_STATUSES)) {
            throw new IllegalArgumentException("Thiết bị hiện không ở trạng thái Sẵn sàng (Ready).");
        }

        User borrower = userRepository.findByUserCodeForUpdate(userCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản người mượn: " + userCode));
        boolean hasOpenTicket = borrowTicketRepository.existsByBorrower_UserIdAndStatusIn(
                borrower.getUserId(), OPEN_TICKET_STATUSES);
        int blockCode = userBorrowBlockCode(borrower, hasOpenTicket);
        if (blockCode == 1) {
            throw new IllegalArgumentException("Tài khoản " + userCode + " đang bị tạm khóa hành chính.");
        }
        if (blockCode == 2) {
            throw new IllegalArgumentException("Tài khoản " + userCode + " đang bị khóa quyền mượn do vi phạm 3-Strike.");
        }
        if (blockCode == 3) {
            throw new IllegalArgumentException("Tài khoản " + userCode + " đang giữ thiết bị khác chưa hoàn trả.");
        }

        LocalDateTime deadline = LocalDateTime.of(now.toLocalDate(), activeShift.getEndTime());

        BorrowTicket ticket = new BorrowTicket();
        ticket.setBorrower(borrower);
        ticket.setDevice(device);
        ticket.setRoom(device.getRoom());
        ticket.setShift(activeShift);
        ticket.setBorrowTime(now);
        ticket.setDeadlineTime(deadline);
        ticket.setStatus("Borrowing");
        BorrowTicket saved = borrowTicketRepository.save(ticket);

        device.setStatus("InUse");
        deviceRepository.save(device);

        User storekeeper = userRepository.findByUserCode(storekeeperCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                storekeeper,
                "CAP_PHAT",
                "Cấp phát " + deviceId + " (Phòng " + device.getRoom().getRoomName() + ") cho "
                        + borrower.getUserCode() + " - " + activeShift.getShiftName() + " (Hạn: " + activeShift.getEndTime() + ")."
        ));
        sseService.broadcast("borrow-update", java.util.Map.of("action", "BORROW", "deviceId", deviceId));
        return saved;
    }

    /**
     * Thu hồi thiết bị luân chuyển trả nguyên vẹn tại Phòng trực theo thời gian thực (UC05).
     */
    @Transactional
    public ReturnResult returnDeviceHealthy(String rawDeviceCode, String storekeeperCode) {
        return returnDeviceHealthyAt(rawDeviceCode, storekeeperCode, LocalDateTime.now(clock));
    }

    /**
     * Thu hồi thiết bị trả nguyên vẹn tại thời điểm chỉ định: đối chiếu mốc chốt ca và cộng điểm phạt 3-Strike nếu trễ hạn (BR-03, BR-04).
     */
    @Transactional
    public ReturnResult returnDeviceHealthyAt(String rawDeviceCode, String storekeeperCode, LocalDateTime now) {
        String deviceId = qrCodeService.extractDeviceId(rawDeviceCode);
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));

        if (!"InUse".equalsIgnoreCase(device.getStatus())) {
            throw new IllegalArgumentException(
                    "Thiết bị " + deviceId + " hiện ở trạng thái '" + device.getStatus()
                            + "', không thể thu hồi (chỉ thu hồi khi đang InUse).");
        }

        Integer ticketId = borrowTicketRepository.findOpenTicketIdByDeviceId(deviceId, OPEN_TICKET_STATUSES)
                .orElseThrow(() -> new IllegalArgumentException("Thiết bị " + deviceId + " hiện không có phiếu mượn đang mở."));
        BorrowTicket ticket = borrowTicketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu mượn #" + ticketId));

        // Khóa người mượn trước khi sửa đổi: thứ tự khóa device → ticket → user
        User borrower = userRepository.findByIdForUpdate(ticket.getBorrower().getUserId())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy người mượn."));

        boolean isLate = "Overdue".equalsIgnoreCase(ticket.getStatus()) || now.isAfter(ticket.getDeadlineTime());
        long lateMinutes = isLate ? Math.max(1, ChronoUnit.MINUTES.between(ticket.getDeadlineTime(), now)) : 0;

        ticket.setReturnTime(now);
        ticket.setStatus("Completed");
        if (isLate) {
            ticket.setNotes("Trả trễ hạn " + lateMinutes + " phút so với mốc chốt ca.");
        }
        borrowTicketRepository.save(ticket);

        device.setStatus("Ready");
        deviceRepository.save(device);

        if (isLate) {
            borrower.incrementPenalty();
            userRepository.save(borrower);
        }

        User storekeeper = userRepository.findByUserCode(storekeeperCode).orElse(null);
        String logDetails = isLate
                ? "Thu hồi trễ hạn phiếu #" + ticket.getTicketId() + " (" + deviceId + ") của " + borrower.getUserCode()
                        + " (+1 phạt, hiện " + borrower.getPenaltyCount() + "/3"
                        + (borrower.isBorrowLocked() ? " - ĐÃ KHÓA 3-STRIKE" : "") + ")."
                : "Thu hồi nguyên vẹn phiếu #" + ticket.getTicketId() + " (" + deviceId + ") của " + borrower.getUserCode() + ".";
        auditLogRepository.save(new AuditLog(storekeeper, "THU_HOI", logDetails));
        sseService.broadcast("borrow-update", java.util.Map.of("action", "RETURN", "deviceId", deviceId));

        return new ReturnResult(
                ticket.getTicketId(),
                deviceId,
                borrower.getUserCode(),
                isLate,
                lateMinutes,
                borrower.getPenaltyCount(),
                borrower.isBorrowLocked()
        );
    }

    /**
     * Báo mất thiết bị luân chuyển: đóng phiếu mượn sang Lost, thiết bị chuyển sang Lost,
     * khóa quyền mượn của người mượn (BR-12). Chỉ áp dụng cho phiếu Borrowing hoặc Overdue.
     */
    @Transactional
    public void markBorrowLost(Integer ticketId, String notes, String storekeeperCode) {
        // Lấy deviceId qua projection (không nạp toàn bộ entity trước khi khóa)
        String deviceId = borrowTicketRepository.findDeviceIdByTicketId(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu mượn #" + ticketId));

        // Thứ tự khóa thống nhất: device → ticket → user (tránh deadlock với các luồng khác)
        Device device = deviceRepository.findByIdForUpdate(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thiết bị: " + deviceId));

        BorrowTicket ticket = borrowTicketRepository.findByIdForUpdate(ticketId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu mượn #" + ticketId));

        if (!"Borrowing".equalsIgnoreCase(ticket.getStatus()) && !"Overdue".equalsIgnoreCase(ticket.getStatus())) {
            throw new IllegalArgumentException(
                    "Phiếu mượn #" + ticketId + " đang ở trạng thái '" + ticket.getStatus()
                            + "', chỉ có thể báo mất khi phiếu đang Borrowing hoặc Overdue.");
        }

        String cleanNotes = notes == null ? "" : notes.trim();
        if (cleanNotes.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập ghi chú mô tả tình trạng thiết bị bị mất.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        ticket.setReturnTime(now);
        ticket.setStatus("Lost");
        ticket.setNotes("Báo mất: " + cleanNotes);
        borrowTicketRepository.save(ticket);

        device.setStatus("Lost");
        deviceRepository.save(device);

        User borrower = userRepository.findByIdForUpdate(ticket.getBorrower().getUserId())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy người mượn."));
        borrower.setBorrowLocked(true);
        userRepository.save(borrower);

        User storekeeper = userRepository.findByUserCode(storekeeperCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                storekeeper,
                "BAO_MAT_THIET_BI",
                "Báo mất thiết bị " + device.getDeviceId() + " (Phòng " + device.getRoom().getRoomName()
                        + ") qua phiếu #" + ticket.getTicketId() + " của " + borrower.getUserCode()
                        + ". Ghi chú: " + cleanNotes + ". Quyền mượn đã bị khóa."
        ));
        sseService.broadcast("borrow-update", java.util.Map.of(
                "action", "MARK_LOST",
                "ticketId", ticketId,
                "deviceId", device.getDeviceId()
        ));
    }

    /**
     * Tác vụ ngầm chạy định kỳ mỗi 30 giây tự động đánh dấu Overdue cho phiếu quá mốc chốt ca không áp dụng ân hạn (BR-03).
     */
    @Scheduled(fixedRate = 30000)
    @Transactional
    public void scheduledMarkOverdue() {
        markOverdueTicketsAt(LocalDateTime.now(clock));
    }

    /**
     * Chuyển trạng thái các phiếu Borrowing đã vượt mốc chốt ca sang Overdue và ghi AuditLogs với UserId = NULL (BR-03).
     */
    @Transactional
    public int markOverdueTicketsAt(LocalDateTime now) {
        // Truy vấn danh sách ID ứng viên trước (không nạp entity vào persistence context trước khi khóa)
        List<Integer> candidateIds = borrowTicketRepository.findOverdueCandidateIds(now);
        int marked = 0;
        for (Integer ticketId : candidateIds) {
            // Khóa phiếu theo thứ tự thống nhất (device → ticket → user): chỉ khóa ticket ở đây
            BorrowTicket ticket = borrowTicketRepository.findByIdForUpdate(ticketId)
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy phiếu #" + ticketId));
            // Kiểm tra lại trạng thái dưới khóa: chỉ chuyển sang Overdue nếu vẫn đang Borrowing,
            // tránh ghi đè trạng thái Completed do luồng trả thiết bị đã xử lý.
            if (!"Borrowing".equalsIgnoreCase(ticket.getStatus())) {
                continue;
            }
            long lateMinutes = Math.max(1, ChronoUnit.MINUTES.between(ticket.getDeadlineTime(), now));
            ticket.setStatus("Overdue");
            borrowTicketRepository.save(ticket);

            auditLogRepository.save(new AuditLog(
                    null,
                    "TRE_HAN_TU_DONG",
                    "Vượt mốc chốt ca: tự động chuyển phiếu #" + ticket.getTicketId()
                            + " (" + ticket.getDevice().getDeviceId() + ") sang Overdue (trễ " + lateMinutes + " phút)."
            ));
            marked++;
        }
        if (marked > 0) {
            sseService.broadcast("borrow-update", java.util.Map.of("action", "OVERDUE", "count", marked));
        }
        return marked;
    }

    /**
     * Lấy danh sách tài khoản đang bị khóa 3-Strike hoặc có điểm vi phạm để Cán bộ quản lý thiết bị theo dõi và mở khóa (UC07).
     */
    @Transactional(readOnly = true)
    public List<User> findPenaltyAccounts(String keyword) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        return userRepository.findPenaltyAccountsByKeyword(kw);
    }

    @Transactional(readOnly = true)
    public Map<Integer, List<BorrowTicket>> getLateTicketsByUser(List<User> users) {
        if (users == null || users.isEmpty()) {
            return Map.of();
        }
        Map<Integer, List<BorrowTicket>> result = new HashMap<>();
        for (User u : users) {
            result.put(u.getUserId(), new ArrayList<>());
        }
        List<Integer> userIds = users.stream().map(User::getUserId).toList();
        borrowTicketRepository.findLateTicketsByBorrowerIds(userIds).stream()
                .collect(Collectors.groupingBy(t -> t.getBorrower().getUserId()))
                .forEach((id, tickets) -> result.put(id, tickets));
        return result;
    }

    /**
     * Mở khóa quyền mượn 3-Strike và đặt lại PenaltyCount = 0 sau khi người dùng giải trình hợp lý tại Phòng trực (UC07, BR-04).
     */
    @Transactional
    public void unlock3StrikeAccount(Integer userId, String reason, String storekeeperCode) {
        User target = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
        if (target.isAdminLocked()) {
            throw new IllegalArgumentException("Tài khoản đang bị khóa hành chính bởi Ban quản lý (Admin), không thể mở khóa tại luồng 3-Strike.");
        }
        if (!target.isBorrowLocked() && target.getPenaltyCount() == 0) {
            throw new IllegalArgumentException("Tài khoản hiện không có điểm vi phạm cần mở khóa.");
        }
        String cleanReason = reason == null ? "" : reason.trim();
        if (cleanReason.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập ghi chú xác nhận giải trình hợp lý.");
        }

        // Chặn mở khóa nếu người mượn còn thiết bị Lost chưa giải quyết
        if (borrowTicketRepository.existsUnresolvedLostByBorrowerUserId(target.getUserId())) {
            throw new IllegalArgumentException("Không thể mở khóa vì " + target.getUserCode() + " còn thiết bị bị mất (Lost) chưa được tìm lại hoặc thanh lý.");
        }

        target.resetPenalty();
        userRepository.save(target);

        User storekeeper = userRepository.findByUserCode(storekeeperCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                storekeeper,
                "MO_KHOA_3_STRIKE",
                "Mở khóa quyền mượn (Reset Penalty = 0) cho " + target.getUserCode() + ". Giải trình: " + cleanReason
        ));
        sseService.broadcast("borrow-update", java.util.Map.of("action", "UNLOCK"));
    }
}