package vn.qnu.edu.thietbiqnu.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;

/**
 * Repository truy vấn bảng IncidentTickets phục vụ tiếp nhận báo hỏng và xử lý sự cố (UC02, UC06, UC10).
 */
public interface IncidentTicketRepository extends JpaRepository<IncidentTicket, Integer> {

    @Query("SELECT i FROM IncidentTicket i "
            + "JOIN FETCH i.device d "
            + "JOIN FETCH d.room "
            + "JOIN FETCH d.category "
            + "JOIN FETCH i.reporter "
            + "LEFT JOIN FETCH i.technician "
            + "ORDER BY CASE WHEN i.status = 'Pending' THEN 0 ELSE 1 END, i.reportTime DESC")
    List<IncidentTicket> findAllWithDetails();

    @Query("SELECT i FROM IncidentTicket i "
            + "JOIN FETCH i.device d "
            + "JOIN FETCH d.room "
            + "JOIN FETCH d.category "
            + "JOIN FETCH i.reporter "
            + "LEFT JOIN FETCH i.technician "
            + "WHERE (:roomId IS NULL OR i.device.room.roomId = :roomId) "
            + "ORDER BY CASE WHEN i.status = 'Pending' THEN 0 ELSE 1 END, i.reportTime DESC")
    List<IncidentTicket> findAllWithDetailsByRoom(@Param("roomId") Integer roomId);

    @Query("SELECT i FROM IncidentTicket i "
            + "JOIN FETCH i.device d "
            + "JOIN FETCH d.room "
            + "JOIN FETCH d.category "
            + "JOIN FETCH i.reporter "
            + "LEFT JOIN FETCH i.technician "
            + "WHERE i.reporter.userId = :reporterId "
            + "ORDER BY i.reportTime DESC")
    List<IncidentTicket> findByReporterId(@Param("reporterId") Integer reporterId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM IncidentTicket i "
            + "JOIN FETCH i.device d "
            + "JOIN FETCH d.room "
            + "JOIN FETCH d.category "
            + "JOIN FETCH i.reporter "
            + "LEFT JOIN FETCH i.technician "
            + "WHERE i.incidentId = :incidentId")
    Optional<IncidentTicket> findByIdForUpdate(@Param("incidentId") Integer incidentId);

    Optional<IncidentTicket> findFirstByDevice_DeviceIdOrderByReportTimeDesc(String deviceId);

    boolean existsByDevice_Room_RoomId(Integer roomId);

    @Query("SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END FROM IncidentTicket i WHERE i.device.deviceId = :deviceId AND (i.status = 'Pending' OR i.status = 'Processing')")
    boolean existsPendingOrProcessingByDeviceId(@Param("deviceId") String deviceId);

    @Query("SELECT CASE WHEN COUNT(i) > 0 THEN true ELSE false END FROM IncidentTicket i WHERE i.device.deviceId = :deviceId AND i.incidentId <> :incidentId AND (i.status = 'Pending' OR i.status = 'Processing')")
    boolean existsOtherPendingOrProcessingByDeviceId(@Param("incidentId") Integer incidentId, @Param("deviceId") String deviceId);

    long countByStatus(String status);

    /**
     * Lấy danh sách phiếu sự cố đã xử lý xong (Resolved/Cancelled) và có ảnh cần dọn,
     * whose reference time is older than cutoff (12 months).
     */
    @Query("SELECT i FROM IncidentTicket i "
            + "JOIN FETCH i.device d "
            + "JOIN FETCH d.room "
            + "JOIN FETCH d.category "
            + "JOIN FETCH i.reporter "
            + "LEFT JOIN FETCH i.technician "
            + "WHERE i.status IN ('Resolved', 'Cancelled') "
            + "AND (i.resolvedTime < :cutoff OR (i.resolvedTime IS NULL AND i.reportTime < :cutoff)) "
            + "AND (i.imagePath IS NOT NULL OR i.resolvedImagePath IS NOT NULL)")
    List<IncidentTicket> findOldResolvedOrCancelledWithImages(@Param("cutoff") LocalDateTime cutoff);
}