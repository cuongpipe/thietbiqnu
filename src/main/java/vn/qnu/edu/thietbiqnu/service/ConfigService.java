package vn.qnu.edu.thietbiqnu.service;

import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ quản lý danh mục Phòng học, Loại thiết bị và Cấu hình ca học (UC13, FR-11).
 */
@Service
@RequiredArgsConstructor
public class ConfigService {

    private final RoomRepository roomRepository;
    private final CategoryRepository categoryRepository;
    private final ShiftConfigRepository shiftConfigRepository;
    private final DeviceRepository deviceRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional(readOnly = true)
    public List<Room> findAllRooms() {
        return roomRepository.findAllByOrderByRoomNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Category> findAllCategories() {
        return categoryRepository.findAllByOrderByCategoryNameAsc();
    }

    @Transactional(readOnly = true)
    public List<ShiftConfig> findAllShifts() {
        return shiftConfigRepository.findAllByOrderByStartTimeAsc();
    }

    /**
     * Thêm mới hoặc cập nhật thông tin phòng học trong danh mục (UC13).
     */
    @Transactional
    public void saveRoom(Integer roomId, String roomName, String building, String roomType, String adminCode) {
        String cleanName = roomName == null ? "" : roomName.trim();
        String cleanBuilding = building == null ? "" : building.trim();
        String cleanType = roomType == null ? "" : roomType.trim();
        if (cleanName.isEmpty() || cleanBuilding.isEmpty() || cleanType.isEmpty()) {
            throw new IllegalArgumentException("Tên phòng, Tòa nhà và Loại phòng không được để trống.");
        }

        Room room = roomId == null ? new Room() : roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phòng học."));
        room.setRoomName(cleanName);
        room.setBuilding(cleanBuilding);
        room.setRoomType(cleanType);
        roomRepository.save(room);

        User admin = userRepository.findByUserCode(adminCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                admin,
                "CAU_HINH_PHONG",
                (roomId == null ? "Thêm mới" : "Cập nhật") + " phòng học " + cleanName + " (" + cleanBuilding + ")"
        ));
    }

    /**
     * Thêm mới hoặc cập nhật loại thiết bị kèm phân nhóm FIXED / ROTATING (UC13).
     * Từ chối đổi groupType nếu loại đó còn thiết bị InUse hoặc còn phiếu Borrowing/Overdue.
     * Đổi tên vẫn được phép.
     */
    @Transactional
    public void saveCategory(Integer categoryId, String categoryName, String groupType, String adminCode) {
        String cleanName = categoryName == null ? "" : categoryName.trim();
        if (cleanName.isEmpty()) {
            throw new IllegalArgumentException("Tên loại thiết bị không được để trống.");
        }
        if (!"FIXED".equalsIgnoreCase(groupType) && !"ROTATING".equalsIgnoreCase(groupType)) {
            throw new IllegalArgumentException("Nhóm quản lý chỉ nhận FIXED (Cố định) hoặc ROTATING (Luân chuyển).");
        }

        Category category = categoryId == null ? new Category() : categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy loại thiết bị."));
        String oldGroupType = category.getGroupType();
        String newGroupType = groupType.toUpperCase();

        // Nếu đổi groupType, phải chắc chắn không còn thiết bị InUse và không còn phiếu mượn mở
        if (categoryId != null && !oldGroupType.equalsIgnoreCase(newGroupType)) {
            if (deviceRepository.existsByCategory_CategoryIdAndStatus(categoryId, "InUse")) {
                throw new IllegalArgumentException(
                        "Không thể đổi nhóm quản lý của \"" + cleanName + "\": còn thiết bị đang trạng thái Sử dụng (InUse).");
            }
            if (borrowTicketRepository.existsByDevice_Category_CategoryIdAndStatusIn(
                    categoryId, java.util.List.of("Borrowing", "Overdue"))) {
                throw new IllegalArgumentException(
                        "Không thể đổi nhóm quản lý của \"" + cleanName + "\": còn phiếu mượn hoặc quá hạn chưa đóng.");
            }
        }

        category.setCategoryName(cleanName);
        category.setGroupType(newGroupType);
        categoryRepository.save(category);

        User admin = userRepository.findByUserCode(adminCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                admin,
                "CAU_HINH_LOAI_THIET_BI",
                (categoryId == null ? "Thêm mới" : "Cập nhật") + " loại thiết bị " + cleanName + " (" + category.getGroupType() + ")"
        ));
    }

    /**
     * Cập nhật hoặc thêm mới khung giờ ca học, chặn giờ kết thúc <= giờ bắt đầu và chặn chồng chéo ca (FR-11.2).
     */
    @Transactional
    public void saveShift(Integer shiftId, String shiftName, LocalTime startTime, LocalTime endTime, String adminCode) {
        String cleanName = shiftName == null ? "" : shiftName.trim();
        if (cleanName.isEmpty() || startTime == null || endTime == null) {
            throw new IllegalArgumentException("Tên ca, giờ bắt đầu và giờ kết thúc không được để trống.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Giờ kết thúc (mốc chốt ca) phải lớn hơn giờ bắt đầu.");
        }

        List<ShiftConfig> allShifts = shiftConfigRepository.findAll();
        for (ShiftConfig other : allShifts) {
            if (shiftId != null && other.getShiftId().equals(shiftId)) {
                continue;
            }
            boolean overlaps = startTime.isBefore(other.getEndTime()) && other.getStartTime().isBefore(endTime);
            if (overlaps) {
                throw new IllegalArgumentException(
                        "Khung giờ bị chồng chéo với " + other.getShiftName()
                                + " (" + other.getStartTime() + " - " + other.getEndTime() + ").");
            }
        }

        ShiftConfig shift = shiftId == null ? new ShiftConfig() : shiftConfigRepository.findById(shiftId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy ca học."));
        shift.setShiftName(cleanName);
        shift.setStartTime(startTime);
        shift.setEndTime(endTime);
        shiftConfigRepository.save(shift);

        User admin = userRepository.findByUserCode(adminCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                admin,
                "CAU_HINH_CA_HOC",
                "Cấu hình " + cleanName + ": " + startTime + " - " + endTime
        ));
    }
}
