package vn.qnu.edu.thietbiqnu.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@Service
public class ImageRetentionService {

    private final IncidentTicketRepository incidentTicketRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final String uploadDir;

    public ImageRetentionService(IncidentTicketRepository incidentTicketRepository,
                                 AuditLogRepository auditLogRepository,
                                 UserRepository userRepository,
                                 @Value("${app.upload.dir:uploads}") String uploadDir) {
        this.incidentTicketRepository = incidentTicketRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.uploadDir = uploadDir;
    }

    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanOldImages() {
        LocalDateTime cutoff = LocalDateTime.now().minusMonths(12);
        List<IncidentTicket> tickets = incidentTicketRepository.findOldResolvedOrCancelledWithImages(cutoff);
        User systemUser = userRepository.findByUserCode("ADMIN01").orElse(null);
        int cleaned = 0;
        for (IncidentTicket t : tickets) {
            boolean changed = false;
            if (t.getImagePath() != null) {
                if (deleteFile(t.getImagePath())) {
                    t.setImagePath(null);
                    changed = true;
                }
            }
            if (t.getResolvedImagePath() != null) {
                if (deleteFile(t.getResolvedImagePath())) {
                    t.setResolvedImagePath(null);
                    changed = true;
                }
            }
            if (changed) {
                incidentTicketRepository.save(t);
                cleaned++;
            }
        }
        if (cleaned > 0) {
            auditLogRepository.save(new AuditLog(systemUser, "RETENTION_CLEAN",
                    "Dọn " + cleaned + " ảnh sự cố cũ hơn 12 tháng."));
        }
    }

    private boolean deleteFile(String webPath) {
        try {
            String filename = webPath.replace("/uploads/", "");
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path target = uploadPath.resolve(filename).normalize();
            if (!target.startsWith(uploadPath)) {
                return false; // path traversal attempt, skip
            }
            return Files.deleteIfExists(target);
        } catch (IOException e) {
            return false;
        }
    }
}
