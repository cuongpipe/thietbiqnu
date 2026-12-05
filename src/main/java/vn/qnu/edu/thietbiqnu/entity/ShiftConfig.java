package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Thực thể cấu hình khung giờ ca học trong ngày làm căn cứ cấp phát và chốt hạn trả (BR-01, BR-09).
 */
@Entity
@Table(name = "ShiftConfigs")
@Getter
@Setter
@NoArgsConstructor
public class ShiftConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ShiftId")
    private Integer shiftId;

    @Column(name = "ShiftName", length = 50, nullable = false)
    private String shiftName;

    @Column(name = "StartTime", nullable = false)
    private LocalTime startTime;

    @Column(name = "EndTime", nullable = false)
    private LocalTime endTime;

    public ShiftConfig(String shiftName, LocalTime startTime, LocalTime endTime) {
        this.shiftName = shiftName;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    /**
     * Kiểm tra thời điểm hiện tại có nằm trong khung giờ hoạt động của ca học hay không (BR-09).
     */
    public boolean isWithinShift(LocalTime time) {
        return !time.isBefore(this.startTime) && !time.isAfter(this.endTime);
    }
}
