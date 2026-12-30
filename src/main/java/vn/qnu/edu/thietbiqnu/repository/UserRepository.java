package vn.qnu.edu.thietbiqnu.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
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

    Optional<User> findByQrToken(String qrToken);

    @Query("SELECT u FROM User u WHERE u.qrToken IS NULL OR u.qrToken = ''")
    List<User> findUsersWithMissingQrToken();

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByResetTokenHash(String resetTokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.resetTokenHash = :resetTokenHash")
    Optional<User> findByResetTokenHashForUpdate(@Param("resetTokenHash") String resetTokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.userCode = :userCode")
    Optional<User> findByUserCodeForUpdate(@Param("userCode") String userCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.userId = :userId")
    Optional<User> findByIdForUpdate(@Param("userId") Integer userId);

    boolean existsByQrToken(String qrToken);

    @Query("SELECT u FROM User u WHERE LOWER(u.userCode) IN :codes")
    List<User> findAllByUserCodeInIgnoreCase(@Param("codes") Collection<String> codes);

    @Query("SELECT u FROM User u WHERE LOWER(u.email) IN :emails")
    List<User> findAllByEmailInIgnoreCase(@Param("emails") Collection<String> emails);

    boolean existsByUserCodeIgnoreCase(String userCode);

    boolean existsByEmailIgnoreCase(String email);

    long countByBorrowLockedTrue();

    @Query("SELECT u FROM User u JOIN FETCH u.role WHERE (?1 IS NULL OR ?1 = '' OR LOWER(u.userCode) LIKE CONCAT('%', ?1, '%') OR LOWER(u.fullName) LIKE CONCAT('%', ?1, '%') OR LOWER(u.email) LIKE CONCAT('%', ?1, '%')) AND (?2 IS NULL OR ?2 = '' OR LOWER(u.role.roleName) = LOWER(?2)) ORDER BY u.createdAt DESC")
    List<User> searchUsers(String kw, String roleName);

    @Query("SELECT u FROM User u JOIN FETCH u.role WHERE (u.borrowLocked = true OR u.penaltyCount > 0) AND (?1 IS NULL OR ?1 = '' OR LOWER(u.userCode) LIKE CONCAT('%', ?1, '%') OR LOWER(u.fullName) LIKE CONCAT('%', ?1, '%') OR LOWER(u.email) LIKE CONCAT('%', ?1, '%')) ORDER BY u.borrowLocked DESC, u.penaltyCount DESC")
    List<User> findPenaltyAccountsByKeyword(String kw);
}