package vn.qnu.edu.thietbiqnu.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.Category;

/**
 * Repository truy vấn bảng Categories.
 */
public interface CategoryRepository extends JpaRepository<Category, Integer> {
    List<Category> findAllByOrderByCategoryNameAsc();
}
