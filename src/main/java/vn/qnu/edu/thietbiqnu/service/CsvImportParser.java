package vn.qnu.edu.thietbiqnu.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/**
 * RFC 4180-style CSV parser used by the user import. Supports quoted fields,
 * escaped quotes and a comma or semicolon delimiter.
 */
final class CsvImportParser {

    private CsvImportParser() {
    }

    static List<String[]> parse(MultipartFile file) throws IOException {
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        content = content.replace("\uFEFF", "");
        if (content.isBlank()) {
            return new ArrayList<>();
        }
        String delimiter = detectDelimiter(content);
        return parse(content, delimiter);
    }

    private static String detectDelimiter(String content) {
        String firstLine = content.lines()
                .filter(line -> !line.trim().isEmpty())
                .findFirst()
                .orElse("");
        int commas = countUnquoted(firstLine, ',');
        int semicolons = countUnquoted(firstLine, ';');
        return semicolons > commas ? ";" : ",";
    }

    private static int countUnquoted(String line, char delimiter) {
        boolean inQuotes = false;
        int count = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (!inQuotes && c == delimiter) {
                count++;
            }
        }
        return count;
    }

    private static List<String[]> parse(String content, String delimiter) {
        List<String[]> rows = new ArrayList<>();
        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        boolean afterClosingQuote = false;
        boolean fieldStarted = false;
        char separator = delimiter.charAt(0);

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                        afterClosingQuote = true;
                    }
                } else {
                    field.append(c);
                }
                continue;
            }
            if (afterClosingQuote && c != separator && c != '\n' && c != '\r') {
                throw new IllegalArgumentException("CSV không hợp lệ: chỉ được có dấu phân cách hoặc xuống dòng sau dấu nháy đóng.");
            }
            if (c == '"') {
                if (fieldStarted || !field.isEmpty()) {
                    throw new IllegalArgumentException("CSV không hợp lệ: dấu nháy phải bắt đầu field.");
                }
                inQuotes = true;
                fieldStarted = true;
            } else if (c == separator) {
                currentRow.add(field.toString());
                field.setLength(0);
                afterClosingQuote = false;
                fieldStarted = false;
            } else if (c == '\n') {
                if (fieldStarted || !field.isEmpty() || !currentRow.isEmpty()) {
                    currentRow.add(field.toString());
                    rows.add(currentRow.toArray(new String[0]));
                    currentRow = new ArrayList<>();
                    field.setLength(0);
                    afterClosingQuote = false;
                    fieldStarted = false;
                }
            } else if (c == '\r') {
                // ignore CR
            } else {
                field.append(c);
                fieldStarted = true;
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("CSV không hợp lệ: field có dấu nháy chưa được đóng.");
        }
        if (fieldStarted || !field.isEmpty() || !currentRow.isEmpty()) {
            currentRow.add(field.toString());
            rows.add(currentRow.toArray(new String[0]));
        }

        List<String[]> nonEmpty = new ArrayList<>();
        for (String[] row : rows) {
            boolean hasValue = false;
            for (String value : row) {
                if (value != null && !value.trim().isEmpty()) {
                    hasValue = true;
                    break;
                }
            }
            if (hasValue) {
                nonEmpty.add(row);
            }
        }
        return nonEmpty;
    }
}
