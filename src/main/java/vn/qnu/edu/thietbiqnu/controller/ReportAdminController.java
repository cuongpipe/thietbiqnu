package vn.qnu.edu.thietbiqnu.controller;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.service.AuthService;
import vn.qnu.edu.thietbiqnu.service.BorrowService;
import vn.qnu.edu.thietbiqnu.service.ConfigService;
import vn.qnu.edu.thietbiqnu.service.ReportService;

/**
 * UC14: thống kê thiết bị, tra cứu AuditLogs và xuất báo cáo Excel/PDF.
 */
@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class ReportAdminController {

    private final AuthService authService;
    private final ConfigService configService;
    private final ReportService reportService;
    private final BorrowService borrowService;

    @GetMapping("/reports")
    public String reportsPage(Authentication authentication,
                              @RequestParam(value = "roomId", required = false) Integer roomId,
                              @RequestParam(value = "keyword", required = false) String keyword,
                              @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                              @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                              @RequestParam(value = "page", defaultValue = "0") int page,
                              Model model) {
        int size = 50;
        var roomDevices = reportService.getDevicesByRoom(roomId);
        var maintenanceDevices = roomDevices.stream()
                .filter(d -> "Maintenance".equalsIgnoreCase(d.getStatus()))
                .toList();
        var disposedDevices = roomDevices.stream()
                .filter(d -> d.isDisposed())
                .toList();
        Page<BorrowTicket> borrowPage = reportService.getBorrowTicketHistory(roomId, fromDate, toDate, page, size);
        Page<AuditLog> auditPage = reportService.searchAuditLogs(keyword, fromDate, toDate, page, size);

        model.addAttribute("currentUser", authService.getByUserCode(authentication.getName()));
        model.addAttribute("rooms", configService.findAllRooms());
        model.addAttribute("stats", reportService.getSummaryStats(roomDevices, reportService.getBorrowTicketHistoryExport(roomId, fromDate, toDate)));
        model.addAttribute("borrowTickets", borrowPage.getContent());
        model.addAttribute("borrowPage", borrowPage);
        model.addAttribute("overdueMinutesByTicket", borrowService.getOpenOverdueMinutesByTicket(borrowPage.getContent()));
        model.addAttribute("maintenanceDevices", maintenanceDevices);
        model.addAttribute("disposedDevices", disposedDevices);
        model.addAttribute("hasIncidentPdfData",
                reportService.hasIncidentOrDisposeData(roomId, maintenanceDevices, disposedDevices));
        model.addAttribute("auditLogs", auditPage.getContent());
        model.addAttribute("auditPage", auditPage);
        model.addAttribute("selectedRoomId", roomId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("fromDate", fromDate);
        model.addAttribute("toDate", toDate);
        return "admin/reports";
    }

    @GetMapping("/reports/excel")
    public Object exportExcel(
            @RequestParam(value = "roomId", required = false) Integer roomId,
            @RequestParam(value = "fromDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(value = "toDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            RedirectAttributes redirectAttributes) {
        try {
            byte[] bytes = reportService.exportBorrowExcel(roomId, fromDate, toDate);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bao-cao-muon-tra.xlsx\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(bytes);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/reports";
        }
    }

    @GetMapping("/reports/pdf")
    public Object exportPdf(
            @RequestParam(value = "roomId", required = false) Integer roomId,
            RedirectAttributes redirectAttributes) {
        try {
            byte[] bytes = reportService.exportIncidentDisposePdf(roomId);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bien-ban-su-co-thiet-bi.pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(bytes);
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/reports";
        }
    }
}
