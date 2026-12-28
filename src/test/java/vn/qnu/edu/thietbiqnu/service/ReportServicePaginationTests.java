package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;

@ExtendWith(MockitoExtension.class)
class ReportServicePaginationTests {

    @Mock
    private BorrowTicketRepository borrowTicketRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private ReportService reportService;

    @Test
    void borrowTicketHistoryTrangTrungGianDungPageable() {
        Page<BorrowTicket> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 50), 0);
        when(borrowTicketRepository.findAllWithDetailsForReport(eq(null), eq(null), eq(null), any()))
                .thenReturn(emptyPage);

        Page<BorrowTicket> result = reportService.getBorrowTicketHistory(null, null, null, 0, 50);

        assertThat(result).isEqualTo(emptyPage);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(borrowTicketRepository).findAllWithDetailsForReport(eq(null), eq(null), eq(null), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void searchAuditLogsTrangTrungGianDungPageable() {
        Page<AuditLog> emptyPage = new PageImpl<>(List.of(), PageRequest.of(2, 50), 0);
        when(auditLogRepository.searchWithFilters(eq(""), eq(null), eq(null), any()))
                .thenReturn(emptyPage);

        Page<AuditLog> result = reportService.searchAuditLogs(null, null, null, 2, 50);

        assertThat(result).isEqualTo(emptyPage);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(auditLogRepository).searchWithFilters(eq(""), eq(null), eq(null), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(50);
    }

    @Test
    void exportDungToanBoDuLieuKhongPhanTrang() {
        List<BorrowTicket> allTickets = List.of(new BorrowTicket(), new BorrowTicket());
        when(borrowTicketRepository.findAllWithDetailsForReportExport(eq(null), eq(null), eq(null)))
                .thenReturn(allTickets);

        List<BorrowTicket> result = reportService.getBorrowTicketHistoryExport(null, null, null);

        assertThat(result).hasSize(2);
    }
}
