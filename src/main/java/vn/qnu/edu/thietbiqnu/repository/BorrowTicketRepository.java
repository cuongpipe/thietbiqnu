package vn.qnu.edu.thietbiqnu.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;

/**
 * Repository truy vấn bảng BorrowTickets phục vụ cấp phát, thu hồi và chốt trễ hạn.
 */
public interface BorrowTicketRepository extends JpaRepository<BorrowTicket, Integer> {

    boolean existsByDevice_DeviceIdAndStatusIn(String deviceId, Collection<String> statuses);

    boolean existsByBorrower_UserIdAndStatusIn(Integer userId, Collection<String> statuses);

    @Query("SELECT COUNT(b) > 0 FROM BorrowTicket b JOIN b.device d WHERE b.borrower.userId = :userId AND b.status IN :statuses AND b.ticketId <> :ticketId AND d.status IN :statuses AND b.ticketId = (SELECT MAX(b2.ticketId) FROM BorrowTicket b2 WHERE b2.device.deviceId = d.deviceId AND b2.status IN :statuses)")
    boolean existsOtherByBorrower_UserIdAndStatusInAndTicketIdNot(@Param("userId") Integer userId,
                                                                  @Param("statuses") Collection<String> statuses,
                                                                  @Param("ticketId") Integer ticketId);

    @Query("SELECT COUNT(b) > 0 FROM BorrowTicket b JOIN b.device d WHERE b.borrower.userId = :userId AND b.status = 'Lost' AND d.status = 'Lost' AND b.ticketId = (SELECT MAX(b2.ticketId) FROM BorrowTicket b2 WHERE b2.device.deviceId = d.deviceId AND b2.status = 'Lost')")
    boolean existsUnresolvedLostByBorrowerUserId(@Param("userId") Integer userId);

    @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.borrower JOIN FETCH b.device JOIN FETCH b.room WHERE b.borrower.userId = :userId AND b.status = 'Lost' ORDER BY COALESCE(b.returnTime, b.borrowTime) DESC, b.ticketId DESC")
    List<BorrowTicket> findLostTicketsByBorrower(@Param("userId") Integer userId, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT b.device.deviceId FROM BorrowTicket b WHERE b.ticketId = :ticketId")
    Optional<String> findDeviceIdByTicketId(@Param("ticketId") Integer ticketId);

    @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.borrower JOIN FETCH b.device JOIN FETCH b.room JOIN FETCH b.shift "
            + "WHERE b.device.deviceId = :deviceId AND b.status IN :statuses")
    Optional<BorrowTicket> findOpenByDeviceId(@Param("deviceId") String deviceId,
                                              @Param("statuses") Collection<String> statuses);

    @Query("SELECT b.ticketId FROM BorrowTicket b WHERE b.device.deviceId = :deviceId AND b.status IN :statuses")
    Optional<Integer> findOpenTicketIdByDeviceId(@Param("deviceId") String deviceId,
                                                 @Param("statuses") Collection<String> statuses);

    @Query("SELECT b FROM BorrowTicket b WHERE b.device.deviceId = :deviceId AND b.status = 'Lost' ORDER BY b.ticketId DESC LIMIT 1")
    Optional<BorrowTicket> findFirstLostByDeviceId(@Param("deviceId") String deviceId);

    @Query(value = "SELECT * FROM BorrowTickets WHERE TicketId = :ticketId FOR UPDATE", nativeQuery = true)
    Optional<BorrowTicket> findByIdForUpdate(@Param("ticketId") Integer ticketId);

    @Query("SELECT b.ticketId FROM BorrowTicket b WHERE b.status = 'Borrowing' AND b.deadlineTime < :now")
    List<Integer> findOverdueCandidateIds(@Param("now") LocalDateTime now);

    @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.borrower JOIN FETCH b.device JOIN FETCH b.room JOIN FETCH b.shift "
            + "WHERE b.status IN ('Borrowing', 'Overdue') ORDER BY b.borrowTime DESC")
    List<BorrowTicket> findAllOpenWithDetails();

    @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.device JOIN FETCH b.room JOIN FETCH b.shift "
            + "WHERE b.borrower.userId = :userId ORDER BY b.borrowTime DESC")
    List<BorrowTicket> findByBorrowerIdWithDetails(@Param("userId") Integer userId);

    @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.borrower JOIN FETCH b.device JOIN FETCH b.room JOIN FETCH b.shift "
            + "WHERE (:roomId IS NULL OR b.room.roomId = :roomId) "
            + "AND (:fromTime IS NULL OR b.borrowTime >= :fromTime) "
            + "AND (:toTime IS NULL OR b.borrowTime <= :toTime) "
            + "ORDER BY b.borrowTime DESC")
    Page<BorrowTicket> findAllWithDetailsForReport(@Param("roomId") Integer roomId,
                                                   @Param("fromTime") LocalDateTime fromTime,
                                                   @Param("toTime") LocalDateTime toTime,
                                                   Pageable pageable);

    @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.borrower JOIN FETCH b.device JOIN FETCH b.room JOIN FETCH b.shift "
            + "WHERE (:roomId IS NULL OR b.room.roomId = :roomId) "
            + "AND (:fromTime IS NULL OR b.borrowTime >= :fromTime) "
            + "AND (:toTime IS NULL OR b.borrowTime <= :toTime) "
            + "ORDER BY b.borrowTime DESC")
    List<BorrowTicket> findAllWithDetailsForReportExport(@Param("roomId") Integer roomId,
                                                         @Param("fromTime") LocalDateTime fromTime,
                                                         @Param("toTime") LocalDateTime toTime);

    long countByStatus(String status);

    @Query("SELECT DISTINCT b.room.roomId FROM BorrowTicket b "
            + "WHERE b.shift.shiftId = :shiftId "
            + "AND b.borrowTime >= :fromTime AND b.borrowTime < :toTime")
    List<Integer> findRoomIdsUsedInShift(@Param("shiftId") Integer shiftId,
                                         @Param("fromTime") LocalDateTime fromTime,
                                         @Param("toTime") LocalDateTime toTime);
        
        
     @Query("SELECT b FROM BorrowTicket b JOIN FETCH b.borrower JOIN FETCH b.device JOIN FETCH b.room JOIN FETCH b.shift "
            + "WHERE b.borrower.userId IN :userIds "
            + "AND (b.status = 'Overdue' OR (b.notes IS NOT NULL AND LOWER(b.notes) LIKE '%trễ%')) "
            + "ORDER BY b.borrowTime DESC")
    List<BorrowTicket> findLateTicketsByBorrowerIds(@Param("userIds") Collection<Integer> userIds);

    boolean existsByDevice_Category_CategoryIdAndStatusIn(Integer categoryId, java.util.Collection<String> statuses);
}
