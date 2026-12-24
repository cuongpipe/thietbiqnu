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
 * Thực thể phiếu báo hỏng sự cố thiết bị phòng học (UC02, UC06, UC10).
 */
@Entity
@Table(name = "IncidentTickets")
@Getter
@Setter
@NoArgsConstructor
public class IncidentTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IncidentId")
    private Integer incidentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ReporterId", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DeviceId", nullable = false)
    private Device device;

    @Column(name = "Description", length = 500, nullable = false)
    private String description;

    @Column(name = "ImagePath", length = 255, nullable = false)
    private String imagePath;

    @Column(name = "ReportTime", nullable = false)
    private LocalDateTime reportTime;

    @Column(name = "Status", length = 50, nullable = false)
    private String status = "Pending";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TechnicianId")
    private User technician;

    @Column(name = "AdminReviewNote", length = 500)
    private String adminReviewNote;

    @Column(name = "ResolutionNote", length = 500)
    private String resolutionNote;

    @Column(name = "ResolvedTime")
    private LocalDateTime resolvedTime;

    @Column(name = "ResolvedImagePath", length = 500)
    private String resolvedImagePath;

    @PrePersist
    protected void onCreate() {
        if (this.reportTime == null) {
            this.reportTime = LocalDateTime.now();
        }
    }
}
