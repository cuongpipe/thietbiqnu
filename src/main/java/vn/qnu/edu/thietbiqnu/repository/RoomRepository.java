package vn.qnu.edu.thietbiqnu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.Room;

/**
 * Repository truy vấn bảng Rooms.
 */
public interface RoomRepository extends JpaRepository<Room, Integer> {
    List<Room> findAllByOrderByRoomNameAsc();
}
