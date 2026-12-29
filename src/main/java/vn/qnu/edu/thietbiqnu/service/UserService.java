package vn.qnu.edu.thietbiqnu.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Set;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.AuditLogRepository;
import vn.qnu.edu.thietbiqnu.repository.RoleRepository;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

/**
 * Dịch vụ quản lý người dùng, phân quyền RBAC, tạm khóa hành chính và import danh sách SV/GV (UC12).
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int USER_CODE_MAX = 50;
    private static final int FULL_NAME_MAX = 100;
    private static final int EMAIL_MAX = 100;
    private static final int USER_TYPE_MAX = 20;
    private static final java.util.regex.Pattern EMAIL_PATTERN = java.util.regex.Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRevocationService sessionRevocationService;
    private final SseService sseService;

    /**
     * Kết quả trả về sau khi import tệp danh sách Sinh viên / Giảng viên.
     */
    public record ImportResult(int importedCount, List<String> errors) {
    }

    /**
     * Tìm kiếm danh sách tài khoản theo từ khóa (UserCode/FullName/Email) và vai trò (UC12).
     */
    @Transactional(readOnly = true)
    public List<User> searchUsers(String keyword, String roleName) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return userRepository.searchUsers(kw, roleName);
    }

    @Transactional(readOnly = true)
    public List<Role> findAllRoles() {
        return roleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public User getById(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản."));
    }

    /**
     * Tạo mới tài khoản người dùng (nhân sự vận hành hoặc SV/GV) với mật khẩu băm BCrypt (UC12).
     */
    @Transactional
    public void createUser(String userCode, String fullName, String email, String rawPassword,
                           String roleName, String userType, boolean mustChangePassword, String adminCode) {
        String cleanCode = userCode == null ? "" : userCode.trim();
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        validateUserFields(cleanCode, cleanName, cleanEmail, userType);
        if (userRepository.existsByUserCodeIgnoreCase(cleanCode)) {
            throw new IllegalArgumentException("Mã tài khoản '" + cleanCode + "' đã tồn tại.");
        }
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("Email '" + cleanEmail + "' đã tồn tại.");
        }

        String actualPassword = (rawPassword == null || rawPassword.isBlank())
                ? "QNU@" + cleanCode : rawPassword.trim();
        if (actualPassword.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự.");
        }

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ: " + roleName));

        User user = new User();
        user.setUserCode(cleanCode);
        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
        user.setPasswordHash(passwordEncoder.encode(actualPassword));
        user.setRole(role);
        user.setUserType("USER".equals(role.getRoleName()) && userType != null && !userType.isBlank()
                ? userType.trim() : null);
        user.setMustChangePassword(mustChangePassword);
        user.setQrToken(generateUniqueQrToken());
        userRepository.save(user);

        User admin = userRepository.findByUserCode(adminCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                admin,
                "TAO_TAI_KHOAN",
                "Tạo tài khoản " + cleanCode + " (" + cleanName + ") với vai trò " + role.getRoleName()
        ));
    }

    /**
     * Cập nhật thông tin cá nhân, phân quyền RBAC hoặc đặt lại mật khẩu cho tài khoản (UC12).
     */
    @Transactional
    public void updateUser(Integer userId, String fullName, String email, String userType,
                           String roleName, String newPassword, boolean mustChangePassword, String adminCode) {
        User target = getById(userId);
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanEmail = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        validateUserFields(target.getUserCode(), cleanName, cleanEmail, userType);
        if (cleanName.isEmpty() || cleanEmail.isEmpty()) {
            throw new IllegalArgumentException("Họ tên và Email không được để trống.");
        }
        if (!target.getEmail().equalsIgnoreCase(cleanEmail) && userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new IllegalArgumentException("Email '" + cleanEmail + "' đã được sử dụng bởi tài khoản khác.");
        }

        Role role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ."));
        if (target.getUserCode().equals(adminCode) && !"ADMIN".equals(role.getRoleName())) {
            throw new IllegalArgumentException("Không thể tự hạ vai trò quản trị của tài khoản đang đăng nhập.");
        }

        boolean roleChanged = !target.getRole().getRoleName().equals(role.getRoleName());
        boolean passwordChanged = false;
        boolean emailChanged = !target.getEmail().equalsIgnoreCase(cleanEmail);

        target.setFullName(cleanName);
        target.setEmail(cleanEmail);
        if (emailChanged) {
            target.setResetTokenHash(null);
            target.setResetTokenExpiry(null);
        }
        target.setRole(role);
        target.setUserType("USER".equals(role.getRoleName()) && userType != null && !userType.isBlank()
                ? userType.trim() : null);

        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.trim().length() < 6) {
                throw new IllegalArgumentException("Mật khẩu đặt lại phải có ít nhất 6 ký tự.");
            }
            target.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
            target.setMustChangePassword(mustChangePassword);
            target.setResetTokenHash(null);
            target.setResetTokenExpiry(null);
            passwordChanged = true;
        }

        userRepository.save(target);

        if (roleChanged || passwordChanged) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sessionRevocationService.expireActiveSessions(target);
                    sseService.closeConnectionsForUser(target.getUserCode(), target.getEmail());
                }
            });
        }

        User admin = userRepository.findByUserCode(adminCode).orElse(null);
        auditLogRepository.save(new AuditLog(
                admin,
                "CAP_NHAT_TAI_KHOAN",
                "Cập nhật thông tin tài khoản " + target.getUserCode() + " (Vai trò: " + role.getRoleName() + ")."
        ));
    }

    /**
     * Tạm khóa hoặc mở khóa hành chính tài khoản (IsAdminLocked), chặn tự khóa chính mình (UC12, BR-04).
     */
    @Transactional
    public void toggleAdminLock(Integer userId, String adminCode) {
        User target = getById(userId);
        if (target.getUserCode().equals(adminCode)) {
            throw new IllegalArgumentException("Không thể tự khóa hành chính tài khoản Admin đang đăng nhập.");
        }

        target.setAdminLocked(!target.isAdminLocked());
        userRepository.save(target);
        if (target.isAdminLocked()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    sessionRevocationService.expireActiveSessions(target);
                    sseService.closeConnectionsForUser(target.getUserCode(), target.getEmail());
                }
            });
        }

        User admin = userRepository.findByUserCode(adminCode).orElse(null);
        String action = target.isAdminLocked() ? "KHOA_HANH_CHINH" : "MO_KHOA_HANH_CHINH";
        String desc = target.isAdminLocked()
                ? "Tạm khóa hành chính tài khoản " + target.getUserCode()
                : "Mở khóa hành chính tài khoản " + target.getUserCode();
        auditLogRepository.save(new AuditLog(admin, action, desc));
    }

    /**
     * Import danh sách Sinh viên / Giảng viên từ tệp Excel (.xlsx) hoặc CSV với 4 cột chuẩn (UC12).
     * Mật khẩu khởi tạo mặc định QNU@[UserCode], mã hóa BCrypt và gắn cờ MustChangePassword = true.
     */
    @Transactional
    public ImportResult importUsersFromFile(MultipartFile file, String adminCode) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn tệp .xlsx hoặc .csv để import.");
        }
        String filename = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        List<String[]> rows;
        try {
            if (filename.endsWith(".xlsx")) {
                rows = readXlsxRows(file);
            } else if (filename.endsWith(".csv")) {
                rows = readCsvRows(file);
            } else {
                throw new IllegalArgumentException("Chỉ hỗ trợ tệp định dạng .xlsx hoặc .csv.");
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Không thể đọc dữ liệu từ tệp đã tải lên: " + ex.getMessage());
        }

        Role userRole = roleRepository.findByRoleName("USER")
                .orElseThrow(() -> new IllegalStateException("Chưa có vai trò USER trong CSDL."));

        int imported = 0;
        List<String> errors = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        // Pre-fetch existing codes/emails in DB to avoid N+1 queries in the loop
        Set<String> codesToCheck = new HashSet<>();
        Set<String> emailsToCheck = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            String[] cols = rows.get(i);
            if (cols.length < 4) continue;
            String code = cols[0].trim();
            String email = cols[2].trim().toLowerCase(Locale.ROOT);
            if ("usercode".equalsIgnoreCase(code)) continue;
            if (!code.isEmpty() && !email.isEmpty()) {
                codesToCheck.add(code.toLowerCase(Locale.ROOT));
                emailsToCheck.add(email);
            }
        }
        Set<String> existingCodes = new HashSet<>();
        Set<String> existingEmails = new HashSet<>();
        if (!codesToCheck.isEmpty()) {
            userRepository.findAllByUserCodeInIgnoreCase(codesToCheck)
                    .forEach(u -> existingCodes.add(u.getUserCode().toLowerCase(Locale.ROOT)));
        }
        if (!emailsToCheck.isEmpty()) {
            userRepository.findAllByEmailInIgnoreCase(emailsToCheck)
                    .forEach(u -> existingEmails.add(u.getEmail().toLowerCase(Locale.ROOT)));
        }

        for (int i = 0; i < rows.size(); i++) {
            String[] cols = rows.get(i);
            int rowNum = i + 1;
            if (cols.length < 4) {
                errors.add("Dòng " + rowNum + ": Thiếu cột dữ liệu (cần đủ 4 cột UserCode, FullName, Email, UserType).");
                continue;
            }
            String code = cols[0].trim();
            String fullName = cols[1].trim();
            String email = cols[2].trim().toLowerCase(Locale.ROOT);
            String userType = normalizeUserType(cols[3].trim());

            if (rowNum == 1 && "usercode".equalsIgnoreCase(code)) {
                continue;
            }
            try {
                validateUserFields(code, fullName, email, userType);
            } catch (IllegalArgumentException ex) {
                errors.add("Dòng " + rowNum + ": " + ex.getMessage());
                continue;
            }
            if (code.isEmpty() || fullName.isEmpty() || email.isEmpty() || userType == null) {
                errors.add("Dòng " + rowNum + ": Dữ liệu không hợp lệ hoặc sai UserType (chỉ nhận Student hoặc Lecturer).");
                continue;
            }
            if (!seenCodes.add(code.toLowerCase(Locale.ROOT)) || existingCodes.contains(code.toLowerCase(Locale.ROOT))) {
                errors.add("Dòng " + rowNum + ": Trùng mã tài khoản '" + code + "'.");
                continue;
            }
            if (!seenEmails.add(email) || existingEmails.contains(email)) {
                errors.add("Dòng " + rowNum + ": Trùng email '" + email + "'.");
                continue;
            }

            User user = new User();
            user.setUserCode(code);
            user.setFullName(fullName);
            user.setEmail(email);
            user.setUserType(userType);
            user.setRole(userRole);
            user.setPasswordHash(passwordEncoder.encode("QNU@" + code));
            user.setMustChangePassword(true);
            user.setQrToken(generateUniqueQrToken());
            userRepository.save(user);
            imported++;
        }

        if (imported > 0) {
            User admin = userRepository.findByUserCode(adminCode).orElse(null);
            auditLogRepository.save(new AuditLog(
                    admin,
                    "IMPORT_NGUOI_DUNG",
                    "Import thành công " + imported + " tài khoản Sinh viên/Giảng viên từ tệp " + file.getOriginalFilename()
            ));
        }

        return new ImportResult(imported, errors);
    }

    /**
     * Sinh tệp Excel (.xlsx) mẫu để Admin tải về điền danh sách Sinh viên/Giảng viên.
     */
    public byte[] generateSampleImportXlsx() {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Users");
            String[][] sample = {
                    {"UserCode", "FullName", "Email", "UserType"},
                    {"4651050101", "Nguyễn Văn An", "4651050101@st.qnu.edu.vn", "Student"},
                    {"QNU0205", "ThS. Lê Thị Bình", "binhle@qnu.edu.vn", "Lecturer"}
            };
            for (int r = 0; r < sample.length; r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < sample[r].length; c++) {
                    row.createCell(c).setCellValue(sample[r][c]);
                }
            }
            for (int c = 0; c < 4; c++) {
                sheet.autoSizeColumn(c);
            }
            wb.write(baos);
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Không thể tạo tệp mẫu Excel.", ex);
        }
    }

    /**
     * Sinh nội dung CSV mẫu (UTF-8 kèm BOM để mở đúng tiếng Việt trên Excel).
     */
    public byte[] generateSampleImportCsv() {
        String csv = "\uFEFFUserCode,FullName,Email,UserType\n"
                + "4651050101,Nguyễn Văn An,4651050101@st.qnu.edu.vn,Student\n"
                + "QNU0205,ThS. Lê Thị Bình,binhle@qnu.edu.vn,Lecturer\n";
        return csv.getBytes(StandardCharsets.UTF_8);
    }

    private List<String[]> readXlsxRows(MultipartFile file) throws IOException {
        List<String[]> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook wb = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = wb.getSheetAt(0);
            for (Row row : sheet) {
                String[] cols = new String[4];
                boolean hasValue = false;
                for (int c = 0; c < 4; c++) {
                    Cell cell = row.getCell(c);
                    cols[c] = cell == null ? "" : formatter.formatCellValue(cell).trim();
                    if (!cols[c].isEmpty()) {
                        hasValue = true;
                    }
                }
                if (hasValue) {
                    rows.add(cols);
                }
            }
        }
        return rows;
    }

    private List<String[]> readCsvRows(MultipartFile file) throws IOException {
        return CsvImportParser.parse(file);
    }

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public static String generateQrToken() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(QrCodeService.QR_TOKEN_CHARS.charAt(
                    SECURE_RANDOM.nextInt(QrCodeService.QR_TOKEN_CHARS.length())));
        }
        return sb.toString();
    }

    private String generateUniqueQrToken() {
        String token;
        do {
            token = generateQrToken();
        } while (userRepository.existsByQrToken(token));
        return token;
    }

    /**
     * Cấp lại mã QR mới cho tài khoản: sinh qrToken duy nhất, lưu DB và invalidate phiên làm việc
     * để mã QR cũ không còn hiệu lực (dùng khi người dùng mất hoặc muốn thay đổi mã QR cá nhân).
     */
    @Transactional
    public void resetQrToken(Long userId) {
        User user = getById(Math.toIntExact(userId));
        String newToken = generateUniqueQrToken();
        user.setQrToken(newToken);
        userRepository.save(user);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sessionRevocationService.expireActiveSessions(user);
                sseService.closeConnectionsForUser(user.getUserCode(), user.getEmail());
            }
        });
    }

    @PostConstruct
    public void backfillQrTokens() {
        List<User> users = userRepository.findUsersWithMissingQrToken();
        for (User u : users) {
            if (u.getQrToken() == null || u.getQrToken().isBlank()) {
                u.setQrToken(generateUniqueQrToken());
                userRepository.save(u);
            }
        }
    }

    private String normalizeUserType(String value) {
        if ("Student".equalsIgnoreCase(value) || "Sinh viên".equalsIgnoreCase(value)) {
            return "Student";
        }
        if ("Lecturer".equalsIgnoreCase(value) || "Giảng viên".equalsIgnoreCase(value)) {
            return "Lecturer";
        }
        return null;
    }

    private void validateUserFields(String userCode, String fullName, String email, String userType) {
        if (userCode == null || userCode.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã tài khoản không được để trống.");
        }
        if (userCode.trim().length() > USER_CODE_MAX) {
            throw new IllegalArgumentException("Mã tài khoản không được vượt quá " + USER_CODE_MAX + " ký tự.");
        }
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Họ tên không được để trống.");
        }
        if (fullName.trim().length() > FULL_NAME_MAX) {
            throw new IllegalArgumentException("Họ tên không được vượt quá " + FULL_NAME_MAX + " ký tự.");
        }
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email không được để trống.");
        }
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        if (cleanEmail.length() > EMAIL_MAX) {
            throw new IllegalArgumentException("Email không được vượt quá " + EMAIL_MAX + " ký tự.");
        }
        if (!EMAIL_PATTERN.matcher(cleanEmail).matches()) {
            throw new IllegalArgumentException("Email không đúng định dạng.");
        }
        if (userType != null && !userType.trim().isEmpty() && userType.trim().length() > USER_TYPE_MAX) {
            throw new IllegalArgumentException("UserType không được vượt quá " + USER_TYPE_MAX + " ký tự.");
        }
    }
}