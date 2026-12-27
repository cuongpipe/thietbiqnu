package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Thực thể người dùng hệ thống, quản lý thông tin định danh, phân quyền và trạng thái khóa 3-Strike.
 */
@Entity
@Table(name = "Users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UserId")
    private Integer userId;

    @Column(name = "UserCode", length = 50, nullable = false, unique = true)
    private String userCode;

    @Column(name = "FullName", length = 100, nullable = false)
    private String fullName;

    @Column(name = "Email", length = 100, nullable = false, unique = true)
    private String email;

    @Column(name = "PasswordHash", length = 255, nullable = false)
    private String passwordHash;

    @Column(name = "UserType", length = 20)
    private String userType;

    @Column(name = "PenaltyCount", nullable = false)
    private int penaltyCount = 0;

    @Column(name = "IsBorrowLocked", nullable = false)
    private boolean borrowLocked = false;

    @Column(name = "IsAdminLocked", nullable = false)
    private boolean adminLocked = false;

    @Column(name = "MustChangePassword", nullable = false)
    private boolean mustChangePassword = false;

    @Column(name = "ResetTokenHash", length = 64)
    private String resetTokenHash;

    @Column(name = "ResetTokenExpiry")
    private LocalDateTime resetTokenExpiry;

    @Column(name = "QrToken", unique = true, length = 32)
    private String qrToken;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "RoleId", nullable = false)
    private Role role;

    @Column(name = "CreatedAt", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    /**
     * Cộng +1 điểm vi phạm trả trễ hạn và tự động khóa quyền mượn khi chạm mốc 3 lần (BR-04).
     */
    public void incrementPenalty() {
        this.penaltyCount += 1;
        if (this.penaltyCount >= 3) {
            this.borrowLocked = true;
        }
    }

    /**
     * Khôi phục quyền mượn và đặt lại bộ đếm vi phạm về 0 sau khi giải trình hợp lý (UC07, BR-04).
     */
    public void resetPenalty() {
        this.penaltyCount = 0;
        this.borrowLocked = false;
    }

    public String getAccountQrContent() {
        if (qrToken == null || qrToken.isBlank()) {
            return "USR-" + userCode;
        }
        return "USR-" + userCode + "-" + qrToken;
    }
}
