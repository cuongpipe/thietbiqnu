package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;

@ExtendWith(MockitoExtension.class)
class ReportServiceFilteringTests {

    @Mock
    private BorrowTicketRepository borrowTicketRepository;

    @Test
    void getBorrowTicketHistoryPushesFiltersToRepository() {
        DeviceRepository deviceRepository = mock(DeviceRepository.class);
        ReportService service = new ReportService(deviceRepository, borrowTicketRepository, mock(
                vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository.class), mock(
                vn.qnu.edu.thietbiqnu.repository.AuditLogRepository.class), java.time.Clock.systemUTC());

        when(borrowTicketRepository.findAllWithDetailsForReport(eq(7),
                eq(LocalDateTime.of(2026, 1, 2, 0, 0)),
                eq(LocalDateTime.of(2026, 1, 3, LocalTime.MAX.getHour(), LocalTime.MAX.getMinute(),
                        LocalTime.MAX.getSecond(), LocalTime.MAX.getNano())), eq(PageRequest.of(0, 50)))).thenReturn(Page.empty());

        Page<BorrowTicket> result = service.getBorrowTicketHistory(7, LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 3), 0, 50);

        assertThat(result.getContent()).isEmpty();
        verify(borrowTicketRepository).findAllWithDetailsForReport(eq(7),
                eq(LocalDateTime.of(2026, 1, 2, 0, 0)),
                eq(LocalDateTime.of(2026, 1, 3, LocalTime.MAX.getHour(), LocalTime.MAX.getMinute(),
                        LocalTime.MAX.getSecond(), LocalTime.MAX.getNano())), eq(PageRequest.of(0, 50)));
    }

    @Test
    void getBorrowTicketHistoryWithoutFiltersPassesNulls() {
        ReportService service = new ReportService(mock(DeviceRepository.class), borrowTicketRepository, mock(
                vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository.class), mock(
                vn.qnu.edu.thietbiqnu.repository.AuditLogRepository.class), java.time.Clock.systemUTC());

        when(borrowTicketRepository.findAllWithDetailsForReport(eq(null), eq(null), eq(null), eq(PageRequest.of(0, 50))))
                .thenReturn(Page.empty());

        Page<BorrowTicket> result = service.getBorrowTicketHistory(null, null, null, 0, 50);

        assertThat(result.getContent()).isEmpty();
        verify(borrowTicketRepository).findAllWithDetailsForReport(eq(null), eq(null), eq(null), eq(PageRequest.of(0, 50)));
    }
}