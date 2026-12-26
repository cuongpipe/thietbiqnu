package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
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
 * Thực thể thiết bị phòng học, sử dụng DeviceId làm khóa chính và mã QR định danh cố định.
 */
@Entity
@Table(name = "Devices")
@Getter
@Setter
@NoArgsConstructor
public class Device {

    @Id
    @Column(name = "DeviceId", length = 50, nullable = false)
    private String deviceId;

    @Column(name = "DeviceName", length = 150, nullable = false)
    private String deviceName;

    @Column(name = "Specifications", length = 500)
    private String specifications;

    @Column(name = "QRCodePath", length = 255)
    private String qrCodePath;

    @Column(name = "Status", length = 50, nullable = false)
    private String status = "Ready";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CategoryId", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RoomId", nullable = false)
    private Room room;

    @Column(name = "CreatedAt", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public boolean isReady() {
        return "Ready".equalsIgnoreCase(status);
    }

    public boolean isDisposed() {
        return "Disposed".equalsIgnoreCase(status);
    }

    public boolean isLost() {
        return "Lost".equalsIgnoreCase(status);
    }
}
