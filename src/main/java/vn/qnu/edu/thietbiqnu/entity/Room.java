package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Thực thể phòng học lý thuyết, phòng máy thực hành (Lab) hoặc kho trực thiết bị.
 */
@Entity
@Table(name = "Rooms")
@Getter
@Setter
@NoArgsConstructor
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RoomId")
    private Integer roomId;

    @Column(name = "RoomName", length = 50, nullable = false)
    private String roomName;

    @Column(name = "Building", length = 50, nullable = false)
    private String building;

    @Column(name = "RoomType", length = 50, nullable = false)
    private String roomType;

    public Room(String roomName, String building, String roomType) {
        this.roomName = roomName;
        this.building = building;
        this.roomType = roomType;
    }
}
