package vn.qnu.edu.thietbiqnu.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.Role;

/**
 * Repository truy vấn bảng Roles.
 */
public interface RoleRepository extends JpaRepository<Role, Integer> {
    Optional<Role> findByRoleName(String roleName);
}
