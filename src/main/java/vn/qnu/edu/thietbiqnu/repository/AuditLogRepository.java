package vn.qnu.edu.thietbiqnu.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;

/**
 * Repository truy vấn bảng AuditLogs phục vụ đối soát và tra cứu nhật ký hệ thống (UC14).
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {

    @Query("SELECT a FROM AuditLog a LEFT JOIN FETCH a.user ORDER BY a.timestamp DESC")
    List<AuditLog> findAllWithUserOrderByTimestampDesc();

    @Query(
            value = "SELECT a FROM AuditLog a LEFT JOIN FETCH a.user WHERE (?1 IS NULL OR ?1 = '' OR LOWER(a.action) LIKE CONCAT('%', ?1, '%') OR LOWER(a.details) LIKE CONCAT('%', ?1, '%') OR (a.user IS NOT NULL AND (LOWER(a.user.userCode) LIKE CONCAT('%', ?1, '%') OR LOWER(a.user.fullName) LIKE CONCAT('%', ?1, '%')))) AND (?2 IS NULL OR a.timestamp >= ?2) AND (?3 IS NULL OR a.timestamp <= ?3) ORDER BY a.timestamp DESC",
            countQuery = "SELECT COUNT(a) FROM AuditLog a LEFT JOIN a.user WHERE (?1 IS NULL OR ?1 = '' OR LOWER(a.action) LIKE CONCAT('%', ?1, '%') OR LOWER(a.details) LIKE CONCAT('%', ?1, '%') OR (a.user IS NOT NULL AND (LOWER(a.user.userCode) LIKE CONCAT('%', ?1, '%') OR LOWER(a.user.fullName) LIKE CONCAT('%', ?1, '%')))) AND (?2 IS NULL OR a.timestamp >= ?2) AND (?3 IS NULL OR a.timestamp <= ?3)")
    Page<AuditLog> searchWithFilters(String kw, LocalDateTime fromDate, LocalDateTime toDate, Pageable pageable);

    @Query("SELECT DISTINCT a FROM AuditLog a LEFT JOIN FETCH a.user WHERE a.action IN ('BAO_MAT_THIET_BI','TIM_LAI_THIET_BI_MAT','NGUNG_SU_DUNG_THIET_BI') ORDER BY a.timestamp DESC")
    Page<AuditLog> findLostRelatedOrderByTimestampDesc(Pageable pageable);
}
