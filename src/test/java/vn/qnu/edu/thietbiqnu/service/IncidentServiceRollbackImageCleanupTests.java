package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class IncidentServiceRollbackImageCleanupTests {

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private IncidentTicketRepository incidentTicketRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BorrowTicketRepository borrowTicketRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private QrCodeService qrCodeService;

    @Mock
    private SseService sseService;

    @Mock
    private TelegramService telegramService;

    @Mock
    private Device device;

    @Mock
    private Category category;

    @InjectMocks
    private IncidentService incidentService;

    @Test
    void fileDuocXoaKhiRollback() throws Exception {
        Path tempDir = Files.createTempDirectory("incident-rollback-test");
        try {
            // Set uploadDir qua reflection
            java.lang.reflect.Field field = IncidentService.class.getDeclaredField("uploadDir");
            field.setAccessible(true);
            field.set(incidentService, tempDir.toString());

            TransactionSynchronizationManager.initSynchronization();
            try {
                // validateAndSavePhoto chỉ ghi file, không dùng device -> không cần stub device
                // Tạo một MultipartFile PNG hop le
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(10, 10, java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                javax.imageio.ImageIO.write(img, "png", baos);
                MockMultipartFile photo = new MockMultipartFile("photo", "test.png", "image/png", baos.toByteArray());

                // Goi reportFixedDeviceIncident (transaction duoc bat dau bo Spring proxy, nhung day la goi truc tiep)
                // De test rollback, goi phuong thuc validateAndSavePhoto qua reflection roi trigger rollback
                var savedImg = getSavedImage(incidentService, photo);
                Path diskPath = savedImg.diskPath();
                assertThat(Files.exists(diskPath)).isTrue();

                // Simulate rollback
                for (var sync : TransactionSynchronizationManager.getSynchronizations()) {
                    sync.afterCompletion(org.springframework.transaction.support.TransactionSynchronization.STATUS_ROLLED_BACK);
                }

                assertThat(Files.notExists(diskPath)).isTrue();
            } finally {
                TransactionSynchronizationManager.clearSynchronization();
            }
        } finally {
            deleteTempDir(tempDir);
        }
    }

    @Test
    void fileDuocGiuKhiCommit() throws Exception {
        Path tempDir = Files.createTempDirectory("incident-commit-test");
        try {
            java.lang.reflect.Field field = IncidentService.class.getDeclaredField("uploadDir");
            field.setAccessible(true);
            field.set(incidentService, tempDir.toString());

            TransactionSynchronizationManager.initSynchronization();
            try {
                // validateAndSavePhoto chỉ ghi file, không dùng device -> không cần stub device
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(10, 10, java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                javax.imageio.ImageIO.write(img, "png", baos);
                MockMultipartFile photo = new MockMultipartFile("photo", "test.png", "image/png", baos.toByteArray());

                var savedImg = getSavedImage(incidentService, photo);
                Path diskPath = savedImg.diskPath();
                assertThat(Files.exists(diskPath)).isTrue();

                // Simulate commit
                for (var sync : TransactionSynchronizationManager.getSynchronizations()) {
                    sync.afterCommit();
                }

                assertThat(Files.exists(diskPath)).isTrue();
            } finally {
                TransactionSynchronizationManager.clearSynchronization();
            }
        } finally {
            deleteTempDir(tempDir);
        }
    }

    private IncidentService.SavedImage getSavedImage(IncidentService svc, MockMultipartFile photo) throws Exception {
        java.lang.reflect.Method method = IncidentService.class.getDeclaredMethod("validateAndSavePhoto", org.springframework.web.multipart.MultipartFile.class);
        method.setAccessible(true);
        return (IncidentService.SavedImage) method.invoke(svc, photo);
    }

    private void deleteTempDir(Path dir) {
        try {
            java.nio.file.Files.walk(dir)
                    .sorted(java.util.Comparator.reverseOrder())
                    .forEach(p -> {
                        try { java.nio.file.Files.delete(p); } catch (IOException ignored) {}
                    });
        } catch (IOException ignored) {}
    }
}
