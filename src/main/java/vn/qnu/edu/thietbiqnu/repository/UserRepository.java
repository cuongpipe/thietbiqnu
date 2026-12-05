package vn.qnu.edu.thietbiqnu.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.User;

/**
 * Repository truy vấn bảng Users phục vụ xác thực, quản lý tài khoản và mở khóa 3-Strike.
 */
public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUserCode(String userCode);

    boolean existsByUserCode(String userCode);

    boolean existsByEmail(String email);

    List<User> findAllByOrderByCreatedAtDesc();

    List<User> findByBorrowLockedTrueOrPenaltyCountGreaterThanOrderByBorrowLockedDescPenaltyCountDesc(int penaltyCount);

    long countByBorrowLockedTrue();
}
