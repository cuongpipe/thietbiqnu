package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

class IncidentServiceReturnToPendingTests {

    private IncidentService newSvc(IncidentTicketRepository incidentRepo,
                                  UserRepository userRepository,
                                  AuditLogRepository auditLogRepository) {
        return new IncidentService(incidentRepo, mock(DeviceRepository.class),
                mock(BorrowTicketRepository.class), userRepository, auditLogRepository,
                mock(QrCodeService.class), mock(SseService.class), mock(TelegramService.class),
                java.time.Clock.systemUTC());
    }

    @Test
    void returnIncidentToPendingChangesStatusAndClearsTechnician() {
        IncidentTicketRepository incidentRepo = mock(IncidentTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        User technician = new User();
        technician.setUserCode("KTV01");
        IncidentTicket ticket = new IncidentTicket();
        ticket.setIncidentId(1);
        ticket.setStatus("Processing");
        ticket.setTechnician(technician);
        Device device = new Device();
        device.setDeviceId("DEV-001");
        ticket.setDevice(device);
        when(incidentRepo.findByIdForUpdate(1)).thenReturn(Optional.of(ticket));
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        IncidentService svc = newSvc(incidentRepo, userRepository, auditLogRepository);
        svc.returnIncidentToPending(1, "ADMIN01", "KTV bị khóa tài khoản");

        assertThat(ticket.getStatus()).isEqualTo("Pending");
        assertThat(ticket.getTechnician()).isNull();
        assertThat(ticket.getAdminReviewNote()).isEqualTo("KTV bị khóa tài khoản");
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void returnIncidentToPendingRequiresReason() {
        IncidentTicketRepository incidentRepo = mock(IncidentTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        IncidentService svc = newSvc(incidentRepo, userRepository, auditLogRepository);

        assertThatThrownBy(() -> svc.returnIncidentToPending(1, "ADMIN01", "   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("lý do");

        verify(incidentRepo, never()).findByIdForUpdate(1);
    }

    @Test
    void returnIncidentToPendingRejectsNonProcessingStatus() {
        IncidentTicketRepository incidentRepo = mock(IncidentTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        IncidentTicket ticket = new IncidentTicket();
        ticket.setIncidentId(2);
        ticket.setStatus("Resolved");
        Device device = new Device();
        device.setDeviceId("DEV-002");
        ticket.setDevice(device);
        when(incidentRepo.findByIdForUpdate(2)).thenReturn(Optional.of(ticket));
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        IncidentService svc = newSvc(incidentRepo, userRepository, auditLogRepository);

        assertThatThrownBy(() -> svc.returnIncidentToPending(2, "ADMIN01", " lý do"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Processing");
    }

    @Test
    void returnIncidentToPendingStoresAuditLogWithPreviousTechnician() {
        IncidentTicketRepository incidentRepo = mock(IncidentTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);

        User technician = new User();
        technician.setUserCode("KTV02");
        IncidentTicket ticket = new IncidentTicket();
        ticket.setIncidentId(3);
        ticket.setStatus("Processing");
        ticket.setTechnician(technician);
        Device device = new Device();
        device.setDeviceId("DEV-003");
        ticket.setDevice(device);
        when(incidentRepo.findByIdForUpdate(3)).thenReturn(Optional.of(ticket));
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        IncidentService svc = newSvc(incidentRepo, userRepository, auditLogRepository);
        svc.returnIncidentToPending(3, "ADMIN01", "KTV đổi vai trò");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        AuditLog log = captor.getValue();
        assertThat(log.getAction()).isEqualTo("TRA_PHIEU_VE_CHO_XU_LY");
        assertThat(log.getDetails()).contains("KTV02").contains("Processing").contains("Pending");
    }

    @Test
    void returnIncidentToPendingBroadcastDoesNotLeakPreviousTechnician() {
        IncidentTicketRepository incidentRepo = mock(IncidentTicketRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);
        SseService sseService = mock(SseService.class);

        User technician = new User();
        technician.setUserCode("KTV02");
        IncidentTicket ticket = new IncidentTicket();
        ticket.setIncidentId(4);
        ticket.setStatus("Processing");
        ticket.setTechnician(technician);
        Device device = new Device();
        device.setDeviceId("DEV-004");
        ticket.setDevice(device);
        when(incidentRepo.findByIdForUpdate(4)).thenReturn(Optional.of(ticket));
        when(userRepository.findByUserCode("ADMIN01")).thenReturn(java.util.Optional.of(new User()));

        IncidentService svc = new IncidentService(incidentRepo, mock(DeviceRepository.class),
                mock(BorrowTicketRepository.class), userRepository, auditLogRepository,
                mock(QrCodeService.class), sseService, mock(TelegramService.class),
                java.time.Clock.systemUTC());
        svc.returnIncidentToPending(4, "ADMIN01", "KTV đổi vai trò");

        ArgumentCaptor<Map<String, Object>> captor = ArgumentCaptor.forClass(Map.class);
        verify(sseService).broadcast(eq("incident-update"), captor.capture());
        Map<String, Object> payload = captor.getValue();
        assertThat(payload).doesNotContainKey("previousTechnician");
        assertThat(payload).containsEntry("incidentId", 4)
                .containsEntry("deviceId", "DEV-004")
                .containsEntry("status", "Pending");
    }
}
