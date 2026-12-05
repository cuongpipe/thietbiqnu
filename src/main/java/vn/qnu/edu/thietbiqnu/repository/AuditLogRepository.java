package vn.qnu.edu.thietbiqnu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;

/**
 * Repository truy vấn bảng AuditLogs phục vụ đối soát và tra cứu nhật ký hệ thống (UC14).
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {

    @Query("SELECT a FROM AuditLog a LEFT JOIN FETCH a.user ORDER BY a.timestamp DESC")
    List<AuditLog> findAllWithUserOrderByTimestampDesc();
}
