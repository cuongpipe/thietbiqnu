package vn.qnu.edu.thietbiqnu.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.BorrowTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.DeviceRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;

/**
 * Dịch vụ thống kê khai thác thiết bị, tra cứu AuditLogs và xuất báo cáo Excel/PDF (UC14, BR-13).
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DeviceRepository deviceRepository;
    private final BorrowTicketRepository borrowTicketRepository;
    private final IncidentTicketRepository incidentTicketRepository;
    private final AuditLogRepository auditLogRepository;
    private final Clock clock;

    public record RoomUsageStat(String roomName, long borrowCount, int percent) {
    }

    public record DashboardReportStats(
            long totalManagedDevices,
            long readyDevices,
            double readyRatePercent,
            long maintenanceDevices,
            long disposedDevices,
            long totalBorrows,
            long lateBorrows,
            double lateRatePercent,
            List<RoomUsageStat> roomUsage
    ) {
    }

    @Transactional(readOnly = true)
    public List<Device> getDevicesByRoom(Integer roomId) {
        return deviceRepository.findAllWithDetails(roomId, null, null);
    }

    @Transactional(readOnly = true)
    public DashboardReportStats getSummaryStats(Integer roomId, LocalDate fromDate, LocalDate toDate) {
        return getSummaryStats(getDevicesByRoom(roomId), getBorrowTicketHistoryExport(roomId, fromDate, toDate));
    }

    public DashboardReportStats getSummaryStats(List<Device> filteredDevices, List<BorrowTicket> borrows) {
        long totalManaged = filteredDevices.stream().filter(d -> !d.isDisposed()).count();
        long ready = filteredDevices.stream().filter(d -> d.isReady()).count();
        long maintenance = filteredDevices.stream().filter(d -> "Maintenance".equalsIgnoreCase(d.getStatus())).count();
        long disposed = filteredDevices.stream().filter(d -> d.isDisposed()).count();
        double readyRate = totalManaged == 0 ? 0.0 : Math.round((ready * 1000.0) / totalManaged) / 10.0;

        long totalBorrows = borrows.size();
        long lateBorrows = borrows.stream()
                .filter(b -> b.getReturnTime() != null && b.getDeadlineTime() != null
                        && b.getReturnTime().isAfter(b.getDeadlineTime()))
                .count();
        double lateRate = totalBorrows == 0 ? 0.0 : Math.round((lateBorrows * 1000.0) / totalBorrows) / 10.0;

        Map<String, Long> byRoom = borrows.stream()
                .collect(Collectors.groupingBy(b -> b.getRoom().getRoomName(), Collectors.counting()));
        long maxCount = byRoom.values().stream().mapToLong(Long::longValue).max().orElse(1L);
        List<RoomUsageStat> roomStats = byRoom.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> new RoomUsageStat(
                        e.getKey(),
                        e.getValue(),
                        (int) Math.round((e.getValue() * 100.0) / maxCount)))
                .toList();

        return new DashboardReportStats(totalManaged, ready, readyRate, maintenance, disposed,
                totalBorrows, lateBorrows, lateRate, roomStats);
    }

    @Transactional(readOnly = true)
    public Page<BorrowTicket> getBorrowTicketHistory(Integer roomId, LocalDate fromDate, LocalDate toDate, int page, int size) {
        LocalDateTime fromTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        return borrowTicketRepository.findAllWithDetailsForReport(roomId, fromTime, toTime, PageRequest.of(page, size));
    }

    @Transactional(readOnly = true)
    public List<BorrowTicket> getBorrowTicketHistoryExport(Integer roomId, LocalDate fromDate, LocalDate toDate) {
        LocalDateTime fromTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        return borrowTicketRepository.findAllWithDetailsForReportExport(roomId, fromTime, toTime);
    }

    @Transactional(readOnly = true)
    public List<Device> getDevicesByStatusAndRoom(String status, Integer roomId) {
        return deviceRepository.findAllWithDetails(roomId, null, status);
    }

    @Transactional(readOnly = true)
    public boolean hasIncidentOrDisposeData(Integer roomId) {
        return hasIncidentOrDisposeData(
                roomId,
                getDevicesByStatusAndRoom("Maintenance", roomId),
                getDevicesByStatusAndRoom("Disposed", roomId)
        );
    }

    @Transactional(readOnly = true)
    public boolean hasIncidentOrDisposeData(Integer roomId,
                                            List<Device> maintenanceDevices,
                                            List<Device> disposedDevices) {
        if (!maintenanceDevices.isEmpty() || !disposedDevices.isEmpty()) {
            return true;
        }
        return roomId == null
                ? incidentTicketRepository.count() > 0
                : incidentTicketRepository.existsByDevice_Room_RoomId(roomId);
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> searchAuditLogs(String keyword, LocalDate fromDate, LocalDate toDate, int page, int size) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        LocalDateTime fromDt = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDt = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        return auditLogRepository.searchWithFilters(kw, fromDt, toDt, PageRequest.of(page, size));
    }

    /**
     * Kết xuất báo cáo thống kê mượn - trả - trễ hạn định dạng Excel (.xlsx) qua Apache POI (UC14, BR-13).
     */
    @Transactional(readOnly = true)
    public byte[] exportBorrowExcel(Integer roomId, LocalDate fromDate, LocalDate toDate) {
        List<BorrowTicket> tickets = getBorrowTicketHistoryExport(roomId, fromDate, toDate);
        if (tickets.isEmpty()) {
            throw new IllegalArgumentException("Không có dữ liệu mượn - trả phù hợp để xuất báo cáo Excel.");
        }
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("ThongKeMuonTra");
            CellStyle headerStyle = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);
            String[] headers = {
                    "Mã phiếu", "Mã người mượn", "Họ tên", "Mã thiết bị", "Tên thiết bị",
                    "Phòng học", "Ca học", "Thời gian mượn", "Hạn chốt ca", "Thời gian trả",
                    "Trạng thái", "Ghi chú"
            };
            Row headerRow = sheet.createRow(0);
            for (int c = 0; c < headers.length; c++) {
                var cell = headerRow.createCell(c);
                cell.setCellValue(headers[c]);
                cell.setCellStyle(headerStyle);
            }
            int r = 1;
            for (BorrowTicket t : tickets) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue("#TK-" + t.getTicketId());
                row.createCell(1).setCellValue(t.getBorrower().getUserCode());
                row.createCell(2).setCellValue(t.getBorrower().getFullName());
                row.createCell(3).setCellValue(t.getDevice().getDeviceId());
                row.createCell(4).setCellValue(t.getDevice().getDeviceName());
                row.createCell(5).setCellValue(t.getRoom().getRoomName());
                row.createCell(6).setCellValue(t.getShift().getShiftName());
                row.createCell(7).setCellValue(t.getBorrowTime().format(DT_FMT));
                row.createCell(8).setCellValue(t.getDeadlineTime().format(DT_FMT));
                row.createCell(9).setCellValue(t.getReturnTime() != null ? t.getReturnTime().format(DT_FMT) : "-");
                row.createCell(10).setCellValue(t.getStatus());
                row.createCell(11).setCellValue(t.getNotes() != null ? t.getNotes() : "");
            }
            for (int c = 0; c < headers.length; c++) {
                sheet.autoSizeColumn(c);
            }
            wb.write(baos);
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể kết xuất báo cáo Excel.", ex);
        }
    }

    /**
     * Kết xuất biên bản tổng hợp sự cố và thiết bị Cần thay thế / Ngừng sử dụng định dạng PDF (UC14, BR-13).
     */
    @Transactional(readOnly = true)
    public byte[] exportIncidentDisposePdf(Integer roomId) {
        List<IncidentTicket> incidents = incidentTicketRepository.findAllWithDetailsByRoom(roomId);
        List<Device> maintenanceList = getDevicesByStatusAndRoom("Maintenance", roomId);
        List<Device> disposedList = getDevicesByStatusAndRoom("Disposed", roomId);

        if (incidents.isEmpty() && maintenanceList.isEmpty() && disposedList.isEmpty()) {
            throw new IllegalArgumentException("Không có dữ liệu sự cố hoặc thiết bị Maintenance/Disposed để xuất biên bản PDF.");
        }

        StringBuilder html = new StringBuilder();
        html.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        html.append("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">");
        html.append("<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><meta charset=\"UTF-8\"/>");
        html.append("<style>");
        html.append("@page { size: A4; margin: 14mm; }");
        html.append("body { font-family: 'AppFont', sans-serif; color: #111827; font-size: 9.5pt; }");
        html.append("h1 { font-size: 13pt; margin: 0 0 4pt 0; }");
        html.append("h2 { font-size: 11pt; margin: 12pt 0 6pt 0; }");
        html.append("p.sub { color: #4B5563; font-size: 8.5pt; margin: 0 0 10pt 0; }");
        html.append("table { width: 100%; border-collapse: collapse; margin-bottom: 10pt; }");
        html.append("th, td { border: 1px solid #CBD5E1; padding: 5pt; text-align: left; vertical-align: top; }");
        html.append("th { background-color: #F3F4F6; font-weight: bold; }");
        html.append("</style></head><body>");
        html.append("<h1>BIÊN BẢN SỰ CỐ &amp; THIẾT BỊ NGỪNG SỬ DỤNG - QNU</h1>");
        html.append("<p class=\"sub\">Ngày lập biên bản: ").append(LocalDate.now(clock).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).append("</p>");

        html.append("<h2>1. Danh sách phiếu sự cố thiết bị (").append(incidents.size()).append(" phiếu)</h2>");
        html.append("<table><tr><th>Mã</th><th>Thiết bị</th><th>Phòng</th><th>Mô tả lỗi</th><th>Trạng thái</th><th>Kết quả KTV</th></tr>");
        if (incidents.isEmpty()) {
            html.append("<tr><td colspan=\"6\">Chưa phát sinh phiếu sự cố nào.</td></tr>");
        } else {
            for (IncidentTicket inc : incidents) {
                html.append("<tr>");
                html.append("<td>#INC-").append(inc.getIncidentId()).append("</td>");
                html.append("<td>").append(PdfUtils.escapeXml(inc.getDevice().getDeviceId())).append(" - ").append(PdfUtils.escapeXml(inc.getDevice().getDeviceName())).append("</td>");
                html.append("<td>").append(PdfUtils.escapeXml(inc.getDevice().getRoom().getRoomName())).append("</td>");
                html.append("<td>").append(PdfUtils.escapeXml(inc.getDescription())).append("</td>");
                html.append("<td>").append(PdfUtils.escapeXml(formatIncidentStatus(inc.getStatus()))).append("</td>");
                html.append("<td>").append(PdfUtils.escapeXml(inc.getResolutionNote() != null ? inc.getResolutionNote() : "-")).append("</td>");
                html.append("</tr>");
            }
        }
        html.append("</table>");

        html.append("<h2>2. Thiết bị Cần thay thế (Maintenance: ").append(maintenanceList.size()).append(") &amp; Ngừng sử dụng (Disposed: ").append(disposedList.size()).append(")</h2>");
        html.append("<table><tr><th>Mã thiết bị</th><th>Tên thiết bị</th><th>Phòng</th><th>Trạng thái</th></tr>");
        if (maintenanceList.isEmpty() && disposedList.isEmpty()) {
            html.append("<tr><td colspan=\"4\">Không có thiết bị nào ở trạng thái Maintenance hoặc Disposed.</td></tr>");
        } else {
            for (Device d : maintenanceList) {
                html.append("<tr><td>").append(PdfUtils.escapeXml(d.getDeviceId())).append("</td><td>")
                        .append(PdfUtils.escapeXml(d.getDeviceName())).append("</td><td>")
                        .append(PdfUtils.escapeXml(d.getRoom().getRoomName())).append("</td><td>Cần thay thế (Maintenance)</td></tr>");
            }
            for (Device d : disposedList) {
                html.append("<tr><td>").append(PdfUtils.escapeXml(d.getDeviceId())).append("</td><td>")
                        .append(PdfUtils.escapeXml(d.getDeviceName())).append("</td><td>")
                        .append(PdfUtils.escapeXml(d.getRoom().getRoomName())).append("</td><td>Đã ngừng sử dụng (Disposed)</td></tr>");
            }
        }
        html.append("</table></body></html>");

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            PdfUtils.registerVietnameseFont(builder);
            builder.withHtmlContent(html.toString(), null);
            builder.toStream(baos);
            builder.run();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể kết xuất biên bản PDF.", ex);
        }
    }

    private String formatIncidentStatus(String status) {
        if ("Pending".equalsIgnoreCase(status)) {
            return "Chờ xử lý";
        }
        if ("Resolved".equalsIgnoreCase(status)) {
            return "Đã khắc phục";
        }
        if ("Maintenance".equalsIgnoreCase(status)) {
            return "Chờ duyệt ngừng sử dụng";
        }
        return status != null ? status : "";
    }
}
