package vn.qnu.edu.thietbiqnu.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.qnu.edu.thietbiqnu.entity.Device;

/**
 * Repository truy vấn bảng Devices kèm thông tin loại thiết bị, phòng học và khóa giao dịch.
 */
public interface DeviceRepository extends JpaRepository<Device, String> {

    @Query("SELECT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room ORDER BY d.createdAt DESC")
    List<Device> findAllWithDetails();

    @Query("SELECT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room WHERE d.deviceId = :deviceId")
    Optional<Device> findByIdWithDetails(@Param("deviceId") String deviceId);

    /**
     * Khóa ghi bi quan (FOR UPDATE) chống tranh chấp cấp phát đồng thời cùng 1 thiết bị (BR-11).
     * Dùng native SQL chuẩn FOR UPDATE để tương thích cả MySQL 8.4 LTS và MariaDB.
     */
    @Query(value = "SELECT * FROM Devices WHERE DeviceId = :deviceId FOR UPDATE", nativeQuery = true)
    Optional<Device> findByIdForUpdate(@Param("deviceId") String deviceId);

    @Query("SELECT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room WHERE d.status <> 'Disposed' ORDER BY d.room.roomName, d.deviceId")
    List<Device> findAllActiveWithDetails();

    @Query("SELECT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room WHERE d.deviceId = :deviceId AND d.status <> 'Disposed'")
    Optional<Device> findActiveByIdWithDetails(@Param("deviceId") String deviceId);

    @Query("SELECT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room WHERE d.room.roomId = :roomId AND d.status <> 'Disposed' ORDER BY d.deviceId")
    List<Device> findActiveByRoomIdWithDetails(@Param("roomId") Integer roomId);

    @Query("SELECT DISTINCT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room WHERE (?1 IS NULL OR d.room.roomId = ?1) AND (?2 IS NULL OR ?2 = '' OR LOWER(d.category.groupType) = LOWER(?2)) AND (?3 IS NULL OR ?3 = '' OR LOWER(d.status) = LOWER(?3)) ORDER BY d.createdAt DESC")
    List<Device> findAllWithDetails(Integer roomId, String groupType, String status);

    @Query("SELECT DISTINCT d FROM Device d JOIN FETCH d.category JOIN FETCH d.room WHERE d.deviceId IN :deviceIds ORDER BY d.room.roomName, d.deviceId")
    List<Device> findByIdsWithDetails(@Param("deviceIds") List<String> deviceIds);

    long countByCategory_GroupTypeAndStatusNot(String groupType, String status);
}
