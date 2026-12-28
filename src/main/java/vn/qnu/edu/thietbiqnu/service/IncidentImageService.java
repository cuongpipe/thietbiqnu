package vn.qnu.edu.thietbiqnu.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Locale;
import java.util.NoSuchElementException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;

@Service
public class IncidentImageService {

    private static final String UPLOAD_PATH_PREFIX = "/uploads/";

    private final IncidentTicketRepository incidentTicketRepository;
    private final Path uploadRoot;

    public IncidentImageService(IncidentTicketRepository incidentTicketRepository,
                                @Value("${app.upload.dir:uploads}") String uploadDir) {
        this.incidentTicketRepository = incidentTicketRepository;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public ServedImage getImage(Integer incidentId, String imageKind, String requesterCode,
                                Collection<String> authorities) {
        IncidentTicket ticket = incidentTicketRepository.findById(incidentId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy ảnh sự cố."));
        verifyAccess(ticket, requesterCode, authorities);

        String storedPath = switch (imageKind) {
            case "original" -> ticket.getImagePath();
            case "resolved" -> ticket.getResolvedImagePath();
            default -> throw new IllegalArgumentException("Loại ảnh không hợp lệ.");
        };
        Path imagePath = resolveImagePath(storedPath);
        return new ServedImage(new FileSystemResource(imagePath), mediaTypeFor(imagePath));
    }

    private void verifyAccess(IncidentTicket ticket, String requesterCode, Collection<String> authorities) {
        if (authorities.contains("ROLE_ADMIN") || authorities.contains("ROLE_TECHNICIAN")) {
            return;
        }
        if (!authorities.contains("ROLE_USER")
                || ticket.getReporter() == null
                || requesterCode == null
                || !ticket.getReporter().getUserCode().equalsIgnoreCase(requesterCode)) {
            throw new AccessDeniedException("Không có quyền xem ảnh phiếu sự cố này.");
        }
    }

    private Path resolveImagePath(String storedPath) {
        if (storedPath == null || !storedPath.startsWith(UPLOAD_PATH_PREFIX)) {
            throw new NoSuchElementException("Không tìm thấy ảnh sự cố.");
        }
        String filename = storedPath.substring(UPLOAD_PATH_PREFIX.length());
        if (filename.isBlank() || filename.contains("/") || filename.contains("\\")
                || filename.equals(".") || filename.equals("..")) {
            throw new NoSuchElementException("Không tìm thấy ảnh sự cố.");
        }

        Path candidate = uploadRoot.resolve(filename).normalize();
        if (!candidate.startsWith(uploadRoot)) {
            throw new NoSuchElementException("Không tìm thấy ảnh sự cố.");
        }

        try {
            Path realRoot = uploadRoot.toRealPath();
            Path realFile = candidate.toRealPath();
            if (!realFile.startsWith(realRoot) || !Files.isRegularFile(realFile)) {
                throw new NoSuchElementException("Không tìm thấy ảnh sự cố.");
            }
            return realFile;
        } catch (IOException ex) {
            throw new NoSuchElementException("Không tìm thấy ảnh sự cố.");
        }
    }

    private MediaType mediaTypeFor(Path imagePath) {
        String filename = imagePath.getFileName().toString().toLowerCase(Locale.ROOT);
        if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (filename.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (filename.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }
        throw new NoSuchElementException("Không tìm thấy ảnh sự cố.");
    }

    public record ServedImage(Resource resource, MediaType mediaType) {
    }
}
