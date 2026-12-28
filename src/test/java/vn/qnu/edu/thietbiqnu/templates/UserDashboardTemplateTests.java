package vn.qnu.edu.thietbiqnu.templates;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class UserDashboardTemplateTests {

    @Test
    void reportIncidentButtonUsesDatasetAndDelegatedClickHandler() throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/templates/user/dashboard.html")) {
            assertThat(input).isNotNull();
            String template = new String(input.readAllBytes(), StandardCharsets.UTF_8);

            assertThat(template)
                    .contains("lookupResultBox?.addEventListener('click'")
                    .contains("reportButton.dataset.deviceId = data.deviceId;")
                    .contains("data-report-incident=\"true\"")
                    .doesNotContain("onclick=")
                    .doesNotContain("onclick=\"jumpToReportIncident('${escapeHtml(data.deviceId)}')");
        }
    }
}
