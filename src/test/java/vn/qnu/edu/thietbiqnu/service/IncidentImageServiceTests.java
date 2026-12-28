package vn.qnu.edu.thietbiqnu.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.security.access.AccessDeniedException;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;

class IncidentImageServiceTests {

    @TempDir
    Path uploadRoot;

    private IncidentTicketRepository incidentTicketRepository;
    private IncidentImageService incidentImageService;
    private IncidentTicket incident;

    @BeforeEach
    void setUp() throws Exception {
        incidentTicketRepository = mock(IncidentTicketRepository.class);
        incidentImageService = new IncidentImageService(incidentTicketRepository, uploadRoot.toString());

        User reporter = new User();
        reporter.setUserCode("owner-user");
        incident = new IncidentTicket();
        incident.setIncidentId(17);
        incident.setReporter(reporter);
        incident.setImagePath("/uploads/original.jpg");
        incident.setResolvedImagePath("/uploads/resolved.png");

        Files.writeString(uploadRoot.resolve("original.jpg"), "original-image");
        Files.writeString(uploadRoot.resolve("resolved.png"), "resolved-image");
        when(incidentTicketRepository.findById(17)).thenReturn(Optional.of(incident));
    }

    @Test
    void ownerCanReadOwnIncidentImage() throws Exception {
        IncidentImageService.ServedImage image = incidentImageService.getImage(
                17, "original", "owner-user", List.of("ROLE_USER"));

        assertThat(image.mediaType().toString()).isEqualTo("image/jpeg");
        assertThat(new String(image.resource().getInputStream().readAllBytes(), StandardCharsets.UTF_8))
                .isEqualTo("original-image");
    }

    @Test
    void differentUserCannotReadIncidentImage() {
        assertThatThrownBy(() -> incidentImageService.getImage(
                17, "original", "other-user", List.of("ROLE_USER")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminAndTechnicianCanReadIncidentImages() {
        assertThat(incidentImageService.getImage(
                17, "original", "admin-user", List.of("ROLE_ADMIN")).resource().exists()).isTrue();
        assertThat(incidentImageService.getImage(
                17, "resolved", "tech-user", List.of("ROLE_TECHNICIAN")).mediaType().toString())
                .isEqualTo("image/png");
    }

    @Test
    void pathTraversalInStoredImageReferenceIsRejected() {
        incident.setImagePath("/uploads/../outside.jpg");

        assertThatThrownBy(() -> incidentImageService.getImage(
                17, "original", "owner-user", List.of("ROLE_USER")))
                .isInstanceOf(java.util.NoSuchElementException.class)
                .hasMessage("Không tìm thấy ảnh sự cố.");
    }
}
