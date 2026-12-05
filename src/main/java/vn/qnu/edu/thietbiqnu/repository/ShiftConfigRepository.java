package vn.qnu.edu.thietbiqnu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;

/**
 * Repository truy vấn bảng ShiftConfigs.
 */
public interface ShiftConfigRepository extends JpaRepository<ShiftConfig, Integer> {
    List<ShiftConfig> findAllByOrderByStartTimeAsc();
}
