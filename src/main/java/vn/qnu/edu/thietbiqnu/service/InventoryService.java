package vn.qnu.edu.thietbiqnu.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ Kiểm kê thiết bị cuối kỳ bằng quét QR liên tiếp theo phòng học và lưu kết quả đối soát vào AuditLogs (UC08, BR-12).
 */
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final DeviceRepository deviceRepository;
    private final RoomRepository roomRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final QrCodeService qrCodeService;

    public record InventoryItem(String deviceId, String deviceName, String status, String note) {
    }

    public record InventoryResult(
            Integer roomId,
            String roomName,
            int ledgerCount,
            List<InventoryItem> matched,
            List<InventoryItem> missing,
            List<InventoryItem> wrongRoom
    ) {
    }

    /**
     * Đối chiếu danh sách mã QR quét thực tế tại phòng học với sổ cái của phòng đó thành 03 nhóm: Khớp, Thiếu, Sai vị trí phòng (BR-12).
     * Thiết bị luân chuyển của phòng đang ở trạng thái InUse được xếp vào nhóm Thiếu kèm nhãn "Đang cho mượn trong ca".
     */
    @Transactional(readOnly = true)
    public InventoryResult reconcileRoomInventory(Integer roomId, List<String> scannedRawCodes) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phòng học cần kiểm kê."));

        Set<String> scannedIds = new LinkedHashSet<>();
        if (scannedRawCodes != null) {
            for (String raw : scannedRawCodes) {
                String clean = qrCodeService.extractDeviceId(raw).toUpperCase(Locale.ROOT);
                if (!clean.isEmpty()) {
                    scannedIds.add(clean);
                }
            }
        }

        List<Device> roomLedger = deviceRepository.findActiveByRoomIdWithDetails(roomId);
        Map<String, Device> ledgerMap = roomLedger.stream()
                .collect(Collectors.toMap(d -> d.getDeviceId().toUpperCase(Locale.ROOT), Function.identity()));

        List<InventoryItem> matched = new ArrayList<>();
        List<InventoryItem> missing = new ArrayList<>();
        List<InventoryItem> wrongRoom = new ArrayList<>();

        for (Device d : roomLedger) {
            String key = d.getDeviceId().toUpperCase(Locale.ROOT);
            if (scannedIds.contains(key)) {
                matched.add(new InventoryItem(d.getDeviceId(), d.getDeviceName(), d.getStatus(), "Đúng sổ cái phòng " + room.getRoomName()));
            } else {
                String note = "InUse".equalsIgnoreCase(d.getStatus())
                        ? "Đang cho mượn trong ca"
                        : "Chưa quét thấy tại phòng";
                missing.add(new InventoryItem(d.getDeviceId(), d.getDeviceName(), d.getStatus(), note));
            }
        }

        // Batch-fetch scanned devices not in ledger to avoid N+1 queries
        List<String> unknownScanned = new ArrayList<>();
        for (String scannedId : scannedIds) {
            if (!ledgerMap.containsKey(scannedId)) {
                unknownScanned.add(scannedId);
            }
        }
        Map<String, Device> otherMap = deviceRepository.findByIdsWithDetails(unknownScanned).stream()
                .filter(d -> !"Disposed".equalsIgnoreCase(d.getStatus()))
                .collect(Collectors.toMap(d -> d.getDeviceId().toUpperCase(Locale.ROOT), Function.identity()));

        for (String scannedId : scannedIds) {
            if (ledgerMap.containsKey(scannedId)) {
                continue;
            }
            Device other = otherMap.get(scannedId);
            if (other != null) {
                wrongRoom.add(new InventoryItem(
                        other.getDeviceId(),
                        other.getDeviceName(),
                        other.getStatus(),
                        "Sổ cái thuộc phòng " + other.getRoom().getRoomName()
                ));
            } else {
                wrongRoom.add(new InventoryItem(
                        scannedId,
                        "Không rõ thiết bị",
                        "Unknown",
                        "Không thuộc sổ cái hoạt động"
                ));
            }
        }

        return new InventoryResult(roomId, room.getRoomName(), roomLedger.size(), matched, missing, wrongRoom);
    }

    /**
     * Lưu kết quả phiên kiểm kê 03 nhóm vào bảng AuditLogs (UC08, BR-12).
     */
    @Transactional
    public InventoryResult saveInventoryAudit(Integer roomId, List<String> scannedRawCodes, String storekeeperCode) {
        InventoryResult result = reconcileRoomInventory(roomId, scannedRawCodes);
        User storekeeper = userRepository.findByUserCode(storekeeperCode).orElse(null);

        String details = String.format(
                "Kiểm kê phòng %s (Sổ cái: %d máy) — Khớp: %d, Thiếu: %d, Sai phòng: %d.",
                result.roomName(),
                result.ledgerCount(),
                result.matched().size(),
                result.missing().size(),
                result.wrongRoom().size()
        );
        auditLogRepository.save(new AuditLog(storekeeper, "KIEM_KE_PHONG", details));
        return result;
    }
}
