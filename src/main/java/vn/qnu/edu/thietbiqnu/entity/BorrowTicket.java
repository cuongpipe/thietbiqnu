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
 * Thực thể phiếu mượn-trả thiết bị luân chuyển theo ca học (UC04, UC05, UC07).
 */
@Entity
@Table(name = "BorrowTickets")
@Getter
@Setter
@NoArgsConstructor
public class BorrowTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TicketId")
    private Integer ticketId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BorrowerId", nullable = false)
    private User borrower;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DeviceId", nullable = false)
    private Device device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RoomId", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ShiftId", nullable = false)
    private ShiftConfig shift;

    @Column(name = "BorrowTime", nullable = false)
    private LocalDateTime borrowTime;

    @Column(name = "DeadlineTime", nullable = false)
    private LocalDateTime deadlineTime;

    @Column(name = "ReturnTime")
    private LocalDateTime returnTime;

    @Column(name = "Status", length = 50, nullable = false)
    private String status = "Borrowing";

    @Column(name = "Notes", length = 500)
    private String notes;

    @PrePersist
    protected void onCreate() {
        if (this.borrowTime == null) {
            this.borrowTime = LocalDateTime.now();
        }
    }

    public boolean isOpen() {
        return "Borrowing".equalsIgnoreCase(status) || "Overdue".equalsIgnoreCase(status);
    }
}
