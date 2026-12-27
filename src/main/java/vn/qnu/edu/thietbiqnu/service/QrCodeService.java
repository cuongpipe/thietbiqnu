package vn.qnu.edu.thietbiqnu.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import vn.qnu.edu.thietbiqnu.entity.Device;

/**
 * Dịch vụ sinh mã QR (Google ZXing), chuẩn hóa chuỗi quét và xuất lưới tem QR PDF khổ A4 (OpenHTMLToPDF).
 */
@Service
public class QrCodeService {

    /**
     * Sinh ảnh mã QR dạng Data URI Base64 (PNG) để hiển thị trực tiếp trên giao diện và PDF.
     */
    public String generateQrBase64(String content, int size) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.CHARACTER_SET, "UTF-8",
                    EncodeHintType.MARGIN, 1
            );
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Không thể sinh mã QR cho: " + content, ex);
        }
    }

    /**
     * Chuẩn hóa mã thiết bị khi quét hoặc nhập tay: hỗ trợ tách DeviceId nếu chuỗi quét là URL.
     */
    public String extractDeviceId(String rawInput) {
        if (rawInput == null) {
            return "";
        }
        String trimmed = rawInput.trim();
        if (trimmed.contains("/")) {
            int lastSlash = trimmed.lastIndexOf('/');
            if (lastSlash >= 0 && lastSlash < trimmed.length() - 1) {
                trimmed = trimmed.substring(lastSlash + 1);
            }
        }
        int queryIdx = trimmed.indexOf('?');
        if (queryIdx > 0) {
            trimmed = trimmed.substring(0, queryIdx);
        }
        return trimmed.trim();
    }

    public record UserQr(String userCode, String qrToken) {
    }

    /**
     * Chuẩn hóa mã người dùng khi quét QR tài khoản: bắt buộc có tiền tố USR-.
     * Hỗ trợ định dạng mới USR-<UserCode>-<QrToken> và cũ USR-<UserCode>.
     */
    public UserQr parseUserQr(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) {
            throw new IllegalArgumentException("Mã QR tài khoản không được để trống.");
        }
        String trimmed = rawInput.trim();
        if (trimmed.contains("/")) {
            int lastSlash = trimmed.lastIndexOf('/');
            if (lastSlash >= 0 && lastSlash < trimmed.length() - 1) {
                trimmed = trimmed.substring(lastSlash + 1);
            }
        }
        int queryIdx = trimmed.indexOf('?');
        if (queryIdx > 0) {
            trimmed = trimmed.substring(0, queryIdx);
        }
        trimmed = trimmed.trim();
        if (!trimmed.toUpperCase().startsWith("USR-")) {
            throw new IllegalArgumentException("Mã QR tài khoản không hợp lệ (bắt buộc định dạng USR-<Mã SV/GV>-<Token>).");
        }
        String rest = trimmed.substring(4).trim();
        if (rest.isEmpty()) {
            throw new IllegalArgumentException("Mã QR tài khoản không hợp lệ.");
        }
        int dashIdx = rest.lastIndexOf('-');
        if (dashIdx > 0 && dashIdx < rest.length() - 1) {
            String possibleToken = rest.substring(dashIdx + 1).trim();
            if (isQrToken(possibleToken)) {
                String userCode = rest.substring(0, dashIdx).trim();
                if (!userCode.isEmpty()) {
                    return new UserQr(userCode, possibleToken);
                }
            }
        }
        return new UserQr(rest, null);
    }

    private static boolean isQrToken(String value) {
        if (value == null || value.length() != 8) {
            return false;
        }
        for (int i = 0; i < value.length(); i++) {
            if (QR_CODE_SERVICE_TOKEN_CHARS.indexOf(value.charAt(i)) < 0) {
                return false;
            }
        }
        return true;
    }

    private static final String QR_CODE_SERVICE_TOKEN_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /**
     * Chuẩn hóa mã người dùng khi quét QR tài khoản: trả về UserCode (tương thích ngược).
     */
    public String extractUserCode(String rawInput) {
        return parseUserQr(rawInput).userCode();
    }

    /**
     * Kết xuất tệp PDF lưới tem mã QR định danh thiết bị khổ A4 chuẩn font tiếng Việt (UC09, BR-13).
     */
    public byte[] exportDeviceQrPdf(List<Device> devices) {
        StringBuilder html = new StringBuilder();
        html.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        html.append("<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\">");
        html.append("<html xmlns=\"http://www.w3.org/1999/xhtml\"><head><meta charset=\"UTF-8\"/>");
        html.append("<style>");
        html.append("@page { size: A4; margin: 12mm; }");
        html.append("body { font-family: 'AppFont', sans-serif; color: #111827; font-size: 10pt; margin: 0; }");
        html.append("h2 { font-size: 13pt; margin: 0 0 8pt 0; color: #111827; }");
        html.append("table { width: 100%; border-collapse: separate; border-spacing: 6pt; table-layout: fixed; }");
        html.append("td.cell { border: 1px solid #CBD5E1; border-radius: 4pt; padding: 8pt; text-align: center; vertical-align: top; width: 33.33%; }");
        html.append("img.qr { width: 88pt; height: 88pt; display: block; margin: 0 auto 4pt auto; }");
        html.append(".code { font-size: 10pt; font-weight: bold; color: #111827; margin-bottom: 2pt; }");
        html.append(".name { font-size: 8.5pt; color: #374151; margin-bottom: 2pt; }");
        html.append(".meta { font-size: 8pt; color: #6B7280; }");
        html.append("</style></head><body>");
        html.append("<h2>TEM MÃ QR ĐỊNH DANH THIẾT BỊ PHÒNG HỌC - QNU</h2>");
        html.append("<table>");

        for (int i = 0; i < devices.size(); i += 3) {
            html.append("<tr>");
            for (int col = 0; col < 3; col++) {
                if (i + col < devices.size()) {
                    Device d = devices.get(i + col);
                    String qrUri = generateQrBase64(d.getDeviceId(), 180);
                    String groupLabel = d.getCategory().isFixed()
                            ? "Cố định" : "Luân chuyển";
                    html.append("<td class=\"cell\">");
                    html.append("<img class=\"qr\" src=\"").append(qrUri).append("\" alt=\"QR\"/>");
                    html.append("<div class=\"code\">").append(PdfUtils.escapeXml(d.getDeviceId())).append("</div>");
                    html.append("<div class=\"name\">").append(PdfUtils.escapeXml(d.getDeviceName())).append("</div>");
                    html.append("<div class=\"meta\">Phòng: ").append(PdfUtils.escapeXml(d.getRoom().getRoomName()))
                            .append(" | ").append(groupLabel).append("</div>");
                    html.append("</td>");
                } else {
                    html.append("<td></td>");
                }
            }
            html.append("</tr>");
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
            throw new IllegalStateException("Không thể kết xuất tệp PDF tem mã QR.", ex);
        }
    }
}

