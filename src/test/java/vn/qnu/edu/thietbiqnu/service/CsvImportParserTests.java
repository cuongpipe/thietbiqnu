package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class CsvImportParserTests {

    @Test
    void parsesCommaSeparatedHeaderAndCommaInsideQuotedName() throws Exception {
        String csv = "UserCode,FullName,Email,UserType\n"
                + "4651050101,\"Nguyễn Văn, An\",a@qnu.edu.vn,Student\n";

        List<String[]> rows = CsvImportParser.parse(new MockMultipartFile(
                "file", "import.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)));

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0)).containsExactly("UserCode", "FullName", "Email", "UserType");
        assertThat(rows.get(1)).containsExactly(
                "4651050101", "Nguyễn Văn, An", "a@qnu.edu.vn", "Student");
    }

    @Test
    void detectsSemicolonDelimiterAndHandlesEscapedQuotes() throws Exception {
        String csv = "UserCode;FullName;Email;UserType\n"
                + "QNU0205;\"Doe \"\"Johnny\"\" Smith\";qnu0205@qnu.edu.vn;Lecturer\n";

        List<String[]> rows = CsvImportParser.parse(new MockMultipartFile(
                "file", "import.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)));

        assertThat(rows).hasSize(2);
        assertThat(rows.get(1)).containsExactly(
                "QNU0205", "Doe \"Johnny\" Smith", "qnu0205@qnu.edu.vn", "Lecturer");
    }

    @Test
    void rejectsCharactersAfterClosingQuote() {
        String csv = "UserCode,FullName,Email,UserType\nU1,\"Alice\"x,a@qnu.edu.vn,Student\n";

        assertThatThrownBy(() -> CsvImportParser.parse(new MockMultipartFile(
                "file", "import.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("sau dấu nháy đóng");
    }

    @Test
    void rejectsQuoteInsideUnquotedField() {
        String csv = "UserCode,FullName,Email,UserType\nU1,Alice\" Jr,a@qnu.edu.vn,Student\n";

        assertThatThrownBy(() -> CsvImportParser.parse(new MockMultipartFile(
                "file", "import.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("dấu nháy phải bắt đầu field");
    }

    @Test
    void rejectsUnclosedQuotedField() {
        String csv = "UserCode,FullName,Email,UserType\nU1,\"Alice,a@qnu.edu.vn,Student\n";

        assertThatThrownBy(() -> CsvImportParser.parse(new MockMultipartFile(
                "file", "import.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chưa được đóng");
    }
}
