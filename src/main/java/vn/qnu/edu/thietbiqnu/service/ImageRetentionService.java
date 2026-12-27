package vn.qnu.edu.thietbiqnu.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallbackWithoutResult;
import org.springframework.transaction.support.TransactionTemplate;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.IncidentTicketRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@Service
public class ImageRetentionService {

    private static final Logger log = LoggerFactory.getLogger(ImageRetentionService.class);

    private final IncidentTicketRepository incidentTicketRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate transactionTemplate;
    private final String uploadDir;

    public ImageRetentionService(IncidentTicketRepository incidentTicketRepository,
                                 AuditLogRepository auditLogRepository,
                                 UserRepository userRepository,
                                 PlatformTransactionManager transactionManager,
                                 @Value("${app.upload.dir:uploads}") String uploadDir) {
        this.incidentTicketRepository = incidentTicketRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.uploadDir = uploadDir;
    }

    public record CleanResult(int deleted, int notFound, int errors, List<String> errorPaths) {
    }

    private enum DeleteResult { DELETED, NOT_FOUND, ERROR }

    @Scheduled(cron = "0 0 2 * * *")
    public CleanResult cleanOldImages() {
        LocalDateTime cutoff = LocalDateTime.now().minusMonths(12);
        List<IncidentTicket> tickets = incidentTicketRepository.findOldResolvedOrCancelledWithImages(cutoff);
        User systemUser = userRepository.findByUserCode("ADMIN01").orElse(null);

        int deleted = 0, notFound = 0, errors = 0;
        List<String> errorPaths = new ArrayList<>();
        final int[] changedCount = {0};
        List<IncidentTicket> ticketsToSave = new ArrayList<>();

        // Xóa file trên đĩa TRƯỚC, chỉ đặt path = null trong DB cho file đã xóa thành công
        // hoặc thực sự không tồn tại. Giữ nguyên path nếu xóa lỗi I/O để lần sau retry.
        for (IncidentTicket t : tickets) {
            boolean changedTicket = false;

            if (t.getImagePath() != null) {
                DeleteResult result = deleteFile(t.getImagePath());
                switch (result) {
                    case DELETED -> {
                        deleted++;
                        t.setImagePath(null);
                        changedTicket = true;
                    }
                    case NOT_FOUND -> {
                        notFound++;
                        t.setImagePath(null);
                        changedTicket = true;
                    }
                    case ERROR -> {
                        errors++;
                        errorPaths.add(t.getImagePath());
                    }
                }
            }

            if (t.getResolvedImagePath() != null) {
                DeleteResult result = deleteFile(t.getResolvedImagePath());
                switch (result) {
                    case DELETED -> {
                        deleted++;
                        t.setResolvedImagePath(null);
                        changedTicket = true;
                    }
                    case NOT_FOUND -> {
                        notFound++;
                        t.setResolvedImagePath(null);
                        changedTicket = true;
                    }
                    case ERROR -> {
                        errors++;
                        errorPaths.add(t.getResolvedImagePath());
                    }
                }
            }

            if (changedTicket) {
                ticketsToSave.add(t);
                changedCount[0]++;
            }
        }

        // Lưu thay đổi DB trong transaction
        transactionTemplate.execute(new TransactionCallbackWithoutResult() {
            @Override
            protected void doInTransactionWithoutResult(TransactionStatus status) {
                for (IncidentTicket t : ticketsToSave) {
                    incidentTicketRepository.save(t);
                }
                if (changedCount[0] > 0) {
                    auditLogRepository.save(new AuditLog(systemUser, "RETENTION_CLEAN",
                            "Dọn " + changedCount[0] + " ảnh sự cố cũ hơn 12 tháng."));
                }
            }
        });

        return new CleanResult(deleted, notFound, errors, List.copyOf(errorPaths));
    }

    private DeleteResult deleteFile(String webPath) {
        try {
            String filename = webPath.replace("/uploads/", "");
            Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path target = uploadPath.resolve(filename).normalize();
            if (!target.startsWith(uploadPath)) {
                log.warn("Path traversal attempt, skip: {}", webPath);
                return DeleteResult.ERROR;
            }
            boolean deleted = Files.deleteIfExists(target);
            return deleted ? DeleteResult.DELETED : DeleteResult.NOT_FOUND;
        } catch (IOException e) {
            log.warn("Khong the xoa file anh: {} - {}", webPath, e.getMessage());
            return DeleteResult.ERROR;
        }
    }
}
