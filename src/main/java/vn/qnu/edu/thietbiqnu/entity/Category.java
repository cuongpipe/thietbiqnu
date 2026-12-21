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
 * Thực thể loại thiết bị, phân tách thành nhóm Cố định (FIXED) hoặc Luân chuyển (ROTATING).
 */
@Entity
@Table(name = "Categories")
@Getter
@Setter
@NoArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CategoryId")
    private Integer categoryId;

    @Column(name = "CategoryName", length = 100, nullable = false)
    private String categoryName;

    @Column(name = "GroupType", length = 50, nullable = false)
    private String groupType;

    public Category(String categoryName, String groupType) {
        this.categoryName = categoryName;
        this.groupType = groupType;
    }

    public boolean isRotating() {
        return "ROTATING".equalsIgnoreCase(groupType);
    }

    public boolean isFixed() {
        return "FIXED".equalsIgnoreCase(groupType);
    }
}
