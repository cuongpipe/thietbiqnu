package vn.qnu.edu.thietbiqnu.service;

import java.io.File;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

public final class PdfUtils {

    private PdfUtils() {
    }

    public static void registerVietnameseFont(PdfRendererBuilder builder) {
        String[] candidates = {
                "C:/Windows/Fonts/arial.ttf",
                "C:/Windows/Fonts/tahoma.ttf",
                "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
        };
        for (String path : candidates) {
            File fontFile = new File(path);
            if (fontFile.exists()) {
                builder.useFont(fontFile, "AppFont");
                return;
            }
        }
    }

    public static String escapeXml(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
