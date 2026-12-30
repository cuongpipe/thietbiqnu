package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.RoomRepository;
import vn.qnu.edu.thietbiqnu.repository.ShiftConfigRepository;

@ExtendWith(MockitoExtension.class)
class GroqAiServiceLimitTests {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private BorrowTicketRepository borrowTicketRepository;

    @Mock
    private ShiftConfigRepository shiftConfigRepository;

    @Mock
    private PlatformTransactionManager transactionManager;

    private GroqAiService newServiceWithClock(Clock clock) {
        return new GroqAiService(
                roomRepository, deviceRepository, borrowTicketRepository, shiftConfigRepository,
                clock, transactionManager, 4500);
    }

    @Test
    @DisplayName("Question too long is rejected")
    void cauHoiQuaDaiBiTuChoi() {
        String longQuestion = "A".repeat(501);
        GroqAiService svc = newServiceWithClock(Clock.systemUTC());
        assertThatThrownBy(() -> svc.askAssistant(longQuestion, "SV01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("quá dài");
    }

    @Test
    @DisplayName("500-character question is processed before API key check")
    void cauHoiDu500KyTuDuocQuaTrinhDuocTrinhTruocKiemTraApiKey() {
        String exactly500 = "A".repeat(500);
        GroqAiService svc = newServiceWithClock(Clock.systemUTC());
        assertThat(svc.askAssistant(exactly500, "SV01"))
                .contains("chua duoc cau hinh");
    }

    @Test
    @DisplayName("Rate limit of 5 requests per minute")
    void rateLimit5YeuCauPhuong() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        GroqAiService svc = newServiceWithClock(fixedClock);

        for (int i = 0; i < 5; i++) {
            assertThat(svc.askAssistant("Hoi ve thiet bi?", "SV01"))
                    .contains("chua duoc cau hinh");
        }

        assertThatThrownBy(() -> svc.askAssistant("Hoi ve thiet bi?", "SV01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vuot gioi han");
    }

    @Test
    @DisplayName("Rate limit is independent per account")
    void rateLimitTungTaiKhoanDocLap() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        GroqAiService svc = newServiceWithClock(fixedClock);

        for (int i = 0; i < 5; i++) {
            assertThat(svc.askAssistant("Hoi?", "SV01"))
                    .contains("chua duoc cau hinh");
        }

        assertThat(svc.askAssistant("Hoi?", "SV02"))
                .contains("chua duoc cau hinh");
    }

    @Test
    @DisplayName("Rate limit expires after one minute")
    void rateLimitHetHanSauMotPhuong() {
        Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        GroqAiService svc = newServiceWithClock(fixedClock);

        for (int i = 0; i < 5; i++) {
            assertThat(svc.askAssistant("Hoi?", "SV01"))
                    .contains("chua duoc cau hinh");
        }

        assertThatThrownBy(() -> svc.askAssistant("Hoi?", "SV01"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("vuot gioi han");

        Clock shiftedClock = Clock.fixed(Instant.parse("2026-01-01T00:01:01Z"), ZoneOffset.UTC);
        GroqAiService svc2 = new GroqAiService(
                roomRepository, deviceRepository, borrowTicketRepository, shiftConfigRepository,
                shiftedClock, transactionManager, 4500);
        assertThat(svc2.askAssistant("Hoi?", "SV01"))
                .contains("chua duoc cau hinh");
    }
}
