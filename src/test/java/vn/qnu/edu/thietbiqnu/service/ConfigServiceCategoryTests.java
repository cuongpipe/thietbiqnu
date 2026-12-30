package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.CategoryRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

class ConfigServiceCategoryTests {

    private ConfigService newSvc(CategoryRepository categoryRepository,
                                 DeviceRepository deviceRepository,
                                 BorrowTicketRepository borrowTicketRepository,
                                 UserRepository userRepository,
                                 AuditLogRepository auditLogRepository) {
        return new ConfigService(
                null, categoryRepository, null, deviceRepository, borrowTicketRepository, userRepository, auditLogRepository);
    }

    @Test
    @DisplayName("Reject group type change when devices are in use")
    void saveCategoryTuChoiDoiGroupTypeKhiConThietBiInUse() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        BorrowTicketRepository borrowTicketRepository = mock(BorrowTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        Category category = new Category("Loay may", "ROTATING");
        category.setCategoryId(1);
        when(categoryRepository.findById(1)).thenReturn(java.util.Optional.of(category));
        when(deviceRepository.existsByCategory_CategoryIdAndStatus(1, "InUse")).thenReturn(true);

        ConfigService svc = newSvc(categoryRepository, deviceRepository, borrowTicketRepository, userRepository, auditLogRepository);

        assertThatThrownBy(() -> svc.saveCategory(1, "Loay may", "FIXED", "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Sử dụng (InUse)");
    }

    @Test
    @DisplayName("Reject group type change when there are pending borrow tickets")
    void saveCategoryTuChoiDoiGroupTypeKhiConPhieuMuonMo() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        BorrowTicketRepository borrowTicketRepository = mock(BorrowTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        Category category = new Category("May in", "ROTATING");
        category.setCategoryId(2);
        when(categoryRepository.findById(2)).thenReturn(java.util.Optional.of(category));
        when(deviceRepository.existsByCategory_CategoryIdAndStatus(2, "InUse")).thenReturn(false);
        when(borrowTicketRepository.existsByDevice_Category_CategoryIdAndStatusIn(
                2, List.of("Borrowing", "Overdue"))).thenReturn(true);

        ConfigService svc = newSvc(categoryRepository, deviceRepository, borrowTicketRepository, userRepository, auditLogRepository);

        assertThatThrownBy(() -> svc.saveCategory(2, "May in", "FIXED", "ADMIN01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("phiếu mượn hoặc quá hạn");
    }

    @Test
    @DisplayName("Allow group type change when no devices are in use and no pending tickets")
    void saveCategoryChoPhepDoiGroupTypeKhiKhongConThietBiDangDungVaKhongConPhieuMuon() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        BorrowTicketRepository borrowTicketRepository = mock(BorrowTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        Category category = new Category("May quet", "ROTATING");
        category.setCategoryId(3);
        when(categoryRepository.findById(3)).thenReturn(java.util.Optional.of(category));
        when(deviceRepository.existsByCategory_CategoryIdAndStatus(3, "InUse")).thenReturn(false);
        when(borrowTicketRepository.existsByDevice_Category_CategoryIdAndStatusIn(
                3, List.of("Borrowing", "Overdue"))).thenReturn(false);
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        ConfigService svc = newSvc(categoryRepository, deviceRepository, borrowTicketRepository, userRepository, auditLogRepository);

        svc.saveCategory(3, "May quet", "FIXED", "ADMIN01");
        assertThat(category.getGroupType()).isEqualTo("FIXED");
    }

    @Test
    @DisplayName("Always allowed to rename category")
    void saveCategoryLuonDuocPhepDoiTen() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        BorrowTicketRepository borrowTicketRepository = mock(BorrowTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        Category category = new Category("Cu sach", "ROTATING");
        category.setCategoryId(4);
        when(categoryRepository.findById(4)).thenReturn(java.util.Optional.of(category));
        when(deviceRepository.existsByCategory_CategoryIdAndStatus(4, "InUse")).thenReturn(true);
        when(borrowTicketRepository.existsByDevice_Category_CategoryIdAndStatusIn(
                4, List.of("Borrowing", "Overdue"))).thenReturn(true);
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        ConfigService svc = newSvc(categoryRepository, deviceRepository, borrowTicketRepository, userRepository, auditLogRepository);

        svc.saveCategory(4, "Tu sach", "ROTATING", "ADMIN01");
        assertThat(category.getCategoryName()).isEqualTo("Tu sach");
        assertThat(category.getGroupType()).isEqualTo("ROTATING");
    }

    @Test
    @DisplayName("New category skips in-use check")
    void saveCategoryMoiKhongBiKiemTraInUse() {
        CategoryRepository categoryRepository = mock(CategoryRepository.class);
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        BorrowTicketRepository borrowTicketRepository = mock(BorrowTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        ConfigService svc = newSvc(categoryRepository, deviceRepository, borrowTicketRepository, userRepository, auditLogRepository);

        svc.saveCategory(null, "Loai moi", "ROTATING", "ADMIN01");
    }
}
