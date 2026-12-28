package vn.qnu.edu.thietbiqnu.templates;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AsyncRefreshTemplateTests {

    @Test
    void sseRefreshesDiscardResponsesFromOlderRequests() throws IOException {
        assertLatestResponseGuard("/templates/user/dashboard.html", "userDashboardRefreshVersion");
        assertLatestResponseGuard("/templates/admin/reports.html", "adminReportsRefreshVersion");
        assertLatestResponseGuard("/templates/storekeeper/dashboard.html", "storekeeperRefreshVersion");
    }

    @Test
    void inventoryReconciliationIgnoresOldRoomResponsesAndCancelsOnClear() throws IOException {
        String template = readTemplate("/templates/storekeeper/inventory.html");

        assertThat(template)
                .contains("let reconcileVersion = 0;")
                .contains("const requestVersion = ++reconcileVersion;")
                .contains("reconcileController.abort();")
                .contains("signal: controller.signal")
                .contains("requestVersion !== reconcileVersion || roomSelect.value !== roomId")
                .contains("if (!roomId) {");
    }

    private void assertLatestResponseGuard(String resourcePath, String versionName) throws IOException {
        String template = readTemplate(resourcePath);
        assertThat(template)
                .contains("let " + versionName + " = 0;")
                .contains("requestVersion !== " + versionName);
    }

    private String readTemplate(String resourcePath) throws IOException {
        try (InputStream input = getClass().getResourceAsStream(resourcePath)) {
            assertThat(input).isNotNull();
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
