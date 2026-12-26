package vn.qnu.edu.thietbiqnu.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.qnu.edu.thietbiqnu.entity.User;

/**
 * Repository truy vấn bảng Users phục vụ xác thực, quản lý tài khoản và mở khóa 3-Strike.
 */
public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUserCode(String userCode);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByResetTokenHash(String resetTokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.userCode = :userCode")
    Optional<User> findByUserCodeForUpdate(@Param("userCode") String userCode);

    boolean existsByUserCode(String userCode);

    boolean existsByUserCodeIgnoreCase(String userCode);

    boolean existsByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findAllByOrderByCreatedAtDesc();

    List<User> findByBorrowLockedTrueOrPenaltyCountGreaterThanOrderByBorrowLockedDescPenaltyCountDesc(int penaltyCount);

    long countByBorrowLockedTrue();
}