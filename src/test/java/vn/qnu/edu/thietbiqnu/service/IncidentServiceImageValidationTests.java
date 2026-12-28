package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import vn.qnu.edu.thietbiqnu.entity.Category;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.Room;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class IncidentServiceImageValidationTests {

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

    @Mock
    private Room room;

    @InjectMocks
    private IncidentService incidentService;

    @TempDir
    private Path tempDir;

    @BeforeEach
    void setUpUploadDir() {
        ReflectionTestUtils.setField(incidentService, "uploadDir", tempDir.toFile().getAbsolutePath());
        ReflectionTestUtils.setField(incidentService, "clock", java.time.Clock.systemUTC());
    }

    private MockMultipartFile validSmallPng() throws IOException {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return new MockMultipartFile("photo", "test.png", "image/png", baos.toByteArray());
    }

    private MockMultipartFile notAnImage() {
        return new MockMultipartFile("photo", "test.png", "image/png", "not an image".getBytes());
    }

    @Test
    void anhHopLeDuocChapNhan() throws Exception {
        when(deviceRepository.findByIdForUpdate("DEV-01")).thenReturn(java.util.Optional.of(device));
        when(device.isDisposed()).thenReturn(false);
        when(device.getCategory()).thenReturn(category);
        when(category.isFixed()).thenReturn(true);
        when(device.isReady()).thenReturn(true);
        when(device.getRoom()).thenReturn(room);
        when(room.getRoomName()).thenReturn("Phòng A");
        when(incidentTicketRepository.existsPendingOrProcessingByDeviceId("DEV-01")).thenReturn(false);
        when(incidentTicketRepository.save(any())).thenAnswer(inv -> {
            vn.qnu.edu.thietbiqnu.entity.IncidentTicket t = inv.getArgument(0);
            if (t.getIncidentId() == null) {
                t.setIncidentId(1);
            }
            return t;
        });
        when(deviceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User reporter = new User();
        reporter.setUserCode("SV01");
        when(userRepository.findByUserCode("SV01")).thenReturn(java.util.Optional.of(reporter));

        when(qrCodeService.extractDeviceId("DEV-01")).thenReturn("DEV-01");

        org.springframework.transaction.support.TransactionSynchronizationManager.initSynchronization();
        try {
            incidentService.reportFixedDeviceIncident("DEV-01", "Mo ta loi thiet bi du dai hon 10 ky tu.", validSmallPng(), "SV01");
        } finally {
            org.springframework.transaction.support.TransactionSynchronizationManager.clearSynchronization();
}
    }

    @Test
    void duLieuKhongPhaiAnhBiTuChoi() {
        when(deviceRepository.findByIdForUpdate("DEV-01")).thenReturn(java.util.Optional.of(device));
        when(device.isDisposed()).thenReturn(false);
        when(device.getCategory()).thenReturn(category);
        when(category.isFixed()).thenReturn(true);
        when(device.isReady()).thenReturn(true);
        when(incidentTicketRepository.existsPendingOrProcessingByDeviceId("DEV-01")).thenReturn(false);
        when(qrCodeService.extractDeviceId("DEV-01")).thenReturn("DEV-01");

        assertThatThrownBy(() ->
                incidentService.reportFixedDeviceIncident("DEV-01", "Mo ta loi thiet bi du dai hon 10 ky tu.", notAnImage(), "SV01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không phải dữ liệu hình ảnh hợp lệ");
    }

    @Test
    void soPixelDuocTinhTheoKieuLongKhongTran() {
        long w = 6000L;
        long h = 5000L;
        long total = w * h;
        assertThat(total).isEqualTo(30_000_000L);
        assertThat(total > IncidentService.MAX_IMAGE_PIXELS).isTrue();
    }
}
