@echo off
chcp 65001 > nul
powershell -NoProfile -ExecutionPolicy Bypass -Command "$c = [System.IO.File]::ReadAllText('%~f0', [System.Text.Encoding]::UTF8); $idx = $c.IndexOf('###POWERSHELL_START###'); Invoke-Expression $c.Substring($idx + 22)"
pause
exit /b
###POWERSHELL_START###

if (Test-Path "pom.xml") {
    $root = "."
} elseif (Test-Path "thietbiqnu\pom.xml") {
    $root = "thietbiqnu"
} else {
    Write-Host "[LOI] Khong tim thay thu muc du an thietbiqnu!" -ForegroundColor Red
    exit 1
}

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$pkgPath = "src\main\java\vn\qnu\edu\thietbiqnu"

function Write-ProjectFile($relPath, $content) {
    $fullPath = Join-Path $root $relPath
    $dir = Split-Path $fullPath -Parent
    if (!(Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
    }
    [System.IO.File]::WriteAllText($fullPath, $content.TrimStart("`r", "`n"), $utf8NoBom)
    Write-Host "[OK] $relPath" -ForegroundColor Green
}

# Tạo thư mục lưu ảnh báo hỏng cục bộ
New-Item -ItemType Directory -Path (Join-Path $root "uploads\incidents") -Force | Out-Null

# Xóa application.properties mặc định để dùng application.yml cho gọn
$defaultProp = Join-Path $root "src\main\resources\application.properties"
if (Test-Path $defaultProp) { Remove-Item $defaultProp -Force }

# 1. application.yml
Write-ProjectFile "src\main\resources\application.yml" @'
server:
  port: 8080
  servlet:
    session:
      cookie:
        http-only: true
        same-site: lax

spring:
  application:
    name: thietbiqnu

  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/thietbiqnu_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8}
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:123456}
    driver-class-name: com.mysql.cj.jdbc.Driver

  jpa:
    hibernate:
      ddl-auto: none
      naming:
        physical-strategy: org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl
    show-sql: false

  sql:
    init:
      mode: always
      schema-locations: classpath:schema.sql

  servlet:
    multipart:
      enabled: true
      max-file-size: -1
      max-request-size: -1

  thymeleaf:
    cache: false

app:
  upload:
    dir: ${UPLOAD_DIR:./uploads}
    incidents-dir: ${UPLOAD_DIR:./uploads}/incidents
  telegram:
    bot-token: ${TELEGRAM_BOT_TOKEN:}
    chat-id: ${TELEGRAM_CHAT_ID:}
  groq:
    api-key: ${GROQ_API_KEY:}
    api-url: https://api.groq.com/openai/v1/chat/completions
    model: llama-3.3-70b-versatile
    timeout-ms: 5000
'@

# 2. schema.sql (9 bảng CSDL)
Write-ProjectFile "src\main\resources\schema.sql" @'
CREATE TABLE IF NOT EXISTS Roles (
    RoleId INT AUTO_INCREMENT PRIMARY KEY,
    RoleName VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Users (
    UserId INT AUTO_INCREMENT PRIMARY KEY,
    UserCode VARCHAR(50) NOT NULL UNIQUE,
    FullName VARCHAR(100) NOT NULL,
    Email VARCHAR(100) NOT NULL UNIQUE,
    PasswordHash VARCHAR(255) NOT NULL,
    UserType VARCHAR(20) NULL,
    PenaltyCount INT NOT NULL DEFAULT 0,
    IsBorrowLocked BOOLEAN NOT NULL DEFAULT FALSE,
    IsAdminLocked BOOLEAN NOT NULL DEFAULT FALSE,
    MustChangePassword BOOLEAN NOT NULL DEFAULT FALSE,
    RoleId INT NOT NULL,
    CreatedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (RoleId) REFERENCES Roles(RoleId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Categories (
    CategoryId INT AUTO_INCREMENT PRIMARY KEY,
    CategoryName VARCHAR(100) NOT NULL,
    GroupType VARCHAR(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Rooms (
    RoomId INT AUTO_INCREMENT PRIMARY KEY,
    RoomName VARCHAR(50) NOT NULL UNIQUE,
    Building VARCHAR(50) NOT NULL,
    RoomType VARCHAR(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS Devices (
    DeviceId VARCHAR(50) PRIMARY KEY,
    DeviceName VARCHAR(150) NOT NULL,
    Specifications VARCHAR(500) NULL,
    QRCodePath VARCHAR(255) NULL,
    Status VARCHAR(50) NOT NULL DEFAULT 'Ready',
    CategoryId INT NOT NULL,
    RoomId INT NOT NULL,
    CreatedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_devices_category FOREIGN KEY (CategoryId) REFERENCES Categories(CategoryId),
    CONSTRAINT fk_devices_room FOREIGN KEY (RoomId) REFERENCES Rooms(RoomId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS ShiftConfigs (
    ShiftId INT AUTO_INCREMENT PRIMARY KEY,
    ShiftName VARCHAR(50) NOT NULL,
    StartTime TIME NOT NULL,
    EndTime TIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS BorrowTickets (
    TicketId INT AUTO_INCREMENT PRIMARY KEY,
    BorrowerId INT NOT NULL,
    DeviceId VARCHAR(50) NOT NULL,
    RoomId INT NOT NULL,
    ShiftId INT NOT NULL,
    BorrowTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    DeadlineTime DATETIME NOT NULL,
    ReturnTime DATETIME NULL,
    Status VARCHAR(50) NOT NULL DEFAULT 'Borrowing',
    Notes VARCHAR(500) NULL,
    CONSTRAINT fk_borrow_user FOREIGN KEY (BorrowerId) REFERENCES Users(UserId),
    CONSTRAINT fk_borrow_device FOREIGN KEY (DeviceId) REFERENCES Devices(DeviceId),
    CONSTRAINT fk_borrow_room FOREIGN KEY (RoomId) REFERENCES Rooms(RoomId),
    CONSTRAINT fk_borrow_shift FOREIGN KEY (ShiftId) REFERENCES ShiftConfigs(ShiftId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS IncidentTickets (
    IncidentId INT AUTO_INCREMENT PRIMARY KEY,
    ReporterId INT NOT NULL,
    DeviceId VARCHAR(50) NOT NULL,
    Description VARCHAR(500) NOT NULL,
    ImagePath VARCHAR(255) NOT NULL,
    ReportTime DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    Status VARCHAR(50) NOT NULL DEFAULT 'Pending',
    TechnicianId INT NULL,
    ResolutionNote VARCHAR(500) NULL,
    ResolvedTime DATETIME NULL,
    CONSTRAINT fk_incident_reporter FOREIGN KEY (ReporterId) REFERENCES Users(UserId),
    CONSTRAINT fk_incident_device FOREIGN KEY (DeviceId) REFERENCES Devices(DeviceId),
    CONSTRAINT fk_incident_tech FOREIGN KEY (TechnicianId) REFERENCES Users(UserId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS AuditLogs (
    LogId INT AUTO_INCREMENT PRIMARY KEY,
    UserId INT NULL,
    Action VARCHAR(100) NOT NULL,
    Timestamp DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    Details TEXT NOT NULL,
    CONSTRAINT fk_audit_user FOREIGN KEY (UserId) REFERENCES Users(UserId)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
'@

# 3. Enums
Write-ProjectFile "$pkgPath\entity\enums\RoleName.java" @'
package vn.qnu.edu.thietbiqnu.entity.enums;
public enum RoleName { ADMIN, STOREKEEPER, TECHNICIAN, USER }
'@

Write-ProjectFile "$pkgPath\entity\enums\GroupType.java" @'
package vn.qnu.edu.thietbiqnu.entity.enums;
public enum GroupType { FIXED, ROTATING }
'@

Write-ProjectFile "$pkgPath\entity\enums\DeviceStatus.java" @'
package vn.qnu.edu.thietbiqnu.entity.enums;
public enum DeviceStatus { Ready, InUse, UnderInspection, Maintenance, Disposed }
'@

Write-ProjectFile "$pkgPath\entity\enums\BorrowStatus.java" @'
package vn.qnu.edu.thietbiqnu.entity.enums;
public enum BorrowStatus { Borrowing, Overdue, Completed, InspectionRequired }
'@

Write-ProjectFile "$pkgPath\entity\enums\IncidentStatus.java" @'
package vn.qnu.edu.thietbiqnu.entity.enums;
public enum IncidentStatus { Pending, Resolved, Maintenance }
'@

# 4. 9 Entities
Write-ProjectFile "$pkgPath\entity\Role.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.qnu.edu.thietbiqnu.entity.enums.RoleName;

@Entity
@Table(name = "Roles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RoleId")
    private Integer roleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "RoleName", nullable = false, unique = true, length = 50)
    private RoleName roleName;
}
'@

Write-ProjectFile "$pkgPath\entity\User.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "Users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UserId")
    private Integer userId;

    @Column(name = "UserCode", nullable = false, unique = true, length = 50)
    private String userCode;

    @Column(name = "FullName", nullable = false, length = 100)
    private String fullName;

    @Column(name = "Email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "PasswordHash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "UserType", length = 20)
    private String userType;

    @Column(name = "PenaltyCount", nullable = false)
    @Builder.Default
    private Integer penaltyCount = 0;

    @Column(name = "IsBorrowLocked", nullable = false)
    @Builder.Default
    private Boolean isBorrowLocked = false;

    @Column(name = "IsAdminLocked", nullable = false)
    @Builder.Default
    private Boolean isAdminLocked = false;

    @Column(name = "MustChangePassword", nullable = false)
    @Builder.Default
    private Boolean mustChangePassword = false;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "RoleId", nullable = false)
    private Role role;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public void incrementPenalty() {
        this.penaltyCount = (this.penaltyCount == null ? 0 : this.penaltyCount) + 1;
        if (this.penaltyCount >= 3) {
            this.isBorrowLocked = true;
        }
    }

    public void resetPenalty() {
        this.penaltyCount = 0;
        this.isBorrowLocked = false;
    }
}
'@

Write-ProjectFile "$pkgPath\entity\Category.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.qnu.edu.thietbiqnu.entity.enums.GroupType;

@Entity
@Table(name = "Categories")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "CategoryId")
    private Integer categoryId;

    @Column(name = "CategoryName", nullable = false, length = 100)
    private String categoryName;

    @Enumerated(EnumType.STRING)
    @Column(name = "GroupType", nullable = false, length = 50)
    private GroupType groupType;
}
'@

Write-ProjectFile "$pkgPath\entity\Room.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "Rooms")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RoomId")
    private Integer roomId;

    @Column(name = "RoomName", nullable = false, unique = true, length = 50)
    private String roomName;

    @Column(name = "Building", nullable = false, length = 50)
    private String building;

    @Column(name = "RoomType", nullable = false, length = 50)
    private String roomType;
}
'@

Write-ProjectFile "$pkgPath\entity\Device.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.qnu.edu.thietbiqnu.entity.enums.DeviceStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "Devices")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Device {
    @Id
    @Column(name = "DeviceId", length = 50)
    private String deviceId;

    @Column(name = "DeviceName", nullable = false, length = 150)
    private String deviceName;

    @Column(name = "Specifications", length = 500)
    private String specifications;

    @Column(name = "QRCodePath", length = 255)
    private String qrCodePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 50)
    @Builder.Default
    private DeviceStatus status = DeviceStatus.Ready;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "CategoryId", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "RoomId", nullable = false)
    private Room room;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public void updateStatus(DeviceStatus newStatus) {
        this.status = newStatus;
    }

    public void markDisposed() {
        this.status = DeviceStatus.Disposed;
    }
}
'@

Write-ProjectFile "$pkgPath\entity\ShiftConfig.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalTime;

@Entity
@Table(name = "ShiftConfigs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ShiftConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ShiftId")
    private Integer shiftId;

    @Column(name = "ShiftName", nullable = false, length = 50)
    private String shiftName;

    @Column(name = "StartTime", nullable = false)
    private LocalTime startTime;

    @Column(name = "EndTime", nullable = false)
    private LocalTime endTime;

    public boolean isWithinShift(LocalTime time) {
        return !time.isBefore(startTime) && !time.isAfter(endTime);
    }
}
'@

Write-ProjectFile "$pkgPath\entity\BorrowTicket.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.qnu.edu.thietbiqnu.entity.enums.BorrowStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "BorrowTickets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BorrowTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TicketId")
    private Integer ticketId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BorrowerId", nullable = false)
    private User borrower;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DeviceId", nullable = false)
    private Device device;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "RoomId", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ShiftId", nullable = false)
    private ShiftConfig shift;

    @Column(name = "BorrowTime", nullable = false)
    @Builder.Default
    private LocalDateTime borrowTime = LocalDateTime.now();

    @Column(name = "DeadlineTime", nullable = false)
    private LocalDateTime deadlineTime;

    @Column(name = "ReturnTime")
    private LocalDateTime returnTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 50)
    @Builder.Default
    private BorrowStatus status = BorrowStatus.Borrowing;

    @Column(name = "Notes", length = 500)
    private String notes;

    public void confirmReturn(LocalDateTime now) {
        this.returnTime = now;
        this.status = BorrowStatus.Completed;
    }

    public void recordDamage(LocalDateTime now, String note) {
        this.returnTime = now;
        this.status = BorrowStatus.InspectionRequired;
        this.notes = note;
    }

    public void markOverdue() {
        this.status = BorrowStatus.Overdue;
    }
}
'@

Write-ProjectFile "$pkgPath\entity\IncidentTicket.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import vn.qnu.edu.thietbiqnu.entity.enums.IncidentStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "IncidentTickets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class IncidentTicket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IncidentId")
    private Integer incidentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ReporterId", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DeviceId", nullable = false)
    private Device device;

    @Column(name = "Description", nullable = false, length = 500)
    private String description;

    @Column(name = "ImagePath", nullable = false, length = 255)
    private String imagePath;

    @Column(name = "ReportTime", nullable = false)
    @Builder.Default
    private LocalDateTime reportTime = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 50)
    @Builder.Default
    private IncidentStatus status = IncidentStatus.Pending;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "TechnicianId")
    private User technician;

    @Column(name = "ResolutionNote", length = 500)
    private String resolutionNote;

    @Column(name = "ResolvedTime")
    private LocalDateTime resolvedTime;
}
'@

Write-ProjectFile "$pkgPath\entity\AuditLog.java" @'
package vn.qnu.edu.thietbiqnu.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "AuditLogs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LogId")
    private Integer logId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "UserId")
    private User user;

    @Column(name = "Action", nullable = false, length = 100)
    private String action;

    @Column(name = "Timestamp", nullable = false)
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    @Column(name = "Details", nullable = false, columnDefinition = "TEXT")
    private String details;
}
'@

# 5. 9 Repositories
Write-ProjectFile "$pkgPath\repository\RoleRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.Role;
import vn.qnu.edu.thietbiqnu.entity.enums.RoleName;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Integer> {
    Optional<Role> findByRoleName(RoleName roleName);
}
'@

Write-ProjectFile "$pkgPath\repository\UserRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.User;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUserCode(String userCode);
    boolean existsByUserCode(String userCode);
    boolean existsByEmail(String email);
    List<User> findByIsBorrowLockedTrue();
}
'@

Write-ProjectFile "$pkgPath\repository\CategoryRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Integer> {}
'@

Write-ProjectFile "$pkgPath\repository\RoomRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.Room;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Integer> {
    Optional<Room> findByRoomName(String roomName);
}
'@

Write-ProjectFile "$pkgPath\repository\DeviceRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.qnu.edu.thietbiqnu.entity.Device;
import vn.qnu.edu.thietbiqnu.entity.enums.DeviceStatus;
import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM Device d WHERE d.deviceId = :deviceId")
    Optional<Device> findByIdForUpdate(@Param("deviceId") String deviceId);

    List<Device> findByStatusNot(DeviceStatus status);
    List<Device> findByRoom_RoomIdAndStatusNot(Integer roomId, DeviceStatus status);
    List<Device> findByStatus(DeviceStatus status);
}
'@

Write-ProjectFile "$pkgPath\repository\ShiftConfigRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.ShiftConfig;
import java.util.List;

public interface ShiftConfigRepository extends JpaRepository<ShiftConfig, Integer> {
    List<ShiftConfig> findAllByOrderByStartTimeAsc();
}
'@

Write-ProjectFile "$pkgPath\repository\BorrowTicketRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.BorrowTicket;
import vn.qnu.edu.thietbiqnu.entity.enums.BorrowStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BorrowTicketRepository extends JpaRepository<BorrowTicket, Integer> {
    boolean existsByBorrower_UserIdAndStatusIn(Integer userId, List<BorrowStatus> statuses);
    Optional<BorrowTicket> findByDevice_DeviceIdAndStatusIn(String deviceId, List<BorrowStatus> statuses);
    List<BorrowTicket> findByStatusAndDeadlineTimeBefore(BorrowStatus status, LocalDateTime now);
    List<BorrowTicket> findByStatusInOrderByBorrowTimeDesc(List<BorrowStatus> statuses);
}
'@

Write-ProjectFile "$pkgPath\repository\IncidentTicketRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.IncidentTicket;
import vn.qnu.edu.thietbiqnu.entity.enums.IncidentStatus;
import java.util.List;

public interface IncidentTicketRepository extends JpaRepository<IncidentTicket, Integer> {
    List<IncidentTicket> findByStatusOrderByReportTimeDesc(IncidentStatus status);
    List<IncidentTicket> findAllByOrderByReportTimeDesc();
}
'@

Write-ProjectFile "$pkgPath\repository\AuditLogRepository.java" @'
package vn.qnu.edu.thietbiqnu.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.qnu.edu.thietbiqnu.entity.AuditLog;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Integer> {
    List<AuditLog> findTop100ByOrderByTimestampDesc();
    List<AuditLog> findByDetailsContainingIgnoreCaseOrderByTimestampDesc(String keyword);
}
'@

# 6. Security & Config
Write-ProjectFile "$pkgPath\security\CustomUserDetails.java" @'
package vn.qnu.edu.thietbiqnu.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import vn.qnu.edu.thietbiqnu.entity.User;
import java.util.Collection;
import java.util.List;

@Getter
public class CustomUserDetails implements UserDetails {
    private final User user;

    public CustomUserDetails(User user) {
        this.user = user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getRoleName().name()));
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getUserCode();
    }

    @Override
    public boolean isAccountNonLocked() {
        return !Boolean.TRUE.equals(user.getIsAdminLocked());
    }

    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }
}
'@

Write-ProjectFile "$pkgPath\security\CustomUserDetailsService.java" @'
package vn.qnu.edu.thietbiqnu.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String userCode) throws UsernameNotFoundException {
        User user = userRepository.findByUserCode(userCode.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Mã tài khoản hoặc mật khẩu không chính xác"));
        return new CustomUserDetails(user);
    }
}
'@

Write-ProjectFile "$pkgPath\config\SchedulingConfig.java" @'
package vn.qnu.edu.thietbiqnu.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class SchedulingConfig {
}
'@

Write-ProjectFile "$pkgPath\config\SecurityConfig.java" @'
package vn.qnu.edu.thietbiqnu.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/images/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/storekeeper/**").hasAnyRole("STOREKEEPER", "ADMIN")
                .requestMatchers("/technician/**").hasAnyRole("TECHNICIAN", "ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("userCode")
                .passwordParameter("password")
                .successHandler((request, response, authentication) -> {
                    var authorities = authentication.getAuthorities();
                    String redirectUrl = "/user/dashboard";
                    if (authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
                        redirectUrl = "/admin/dashboard";
                    } else if (authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_STOREKEEPER"))) {
                        redirectUrl = "/storekeeper/scanner";
                    } else if (authorities.stream().anyMatch(a -> a.getAuthority().equals("ROLE_TECHNICIAN"))) {
                        redirectUrl = "/technician/dashboard";
                    }
                    response.sendRedirect(redirectUrl);
                })
                .failureHandler((request, response, exception) -> {
                    String errorType = (exception instanceof LockedException) ? "locked" : "bad_credentials";
                    response.sendRedirect("/login?error=" + errorType);
                })
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );

        return http.build();
    }
}
'@

Write-ProjectFile "$pkgPath\config\FirstLoginInterceptor.java" @'
package vn.qnu.edu.thietbiqnu.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import vn.qnu.edu.thietbiqnu.security.CustomUserDetails;

@Component
public class FirstLoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        if (uri.startsWith("/change-password") || uri.startsWith("/logout")
                || uri.startsWith("/css") || uri.startsWith("/js")) {
            return true;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails userDetails) {
            if (Boolean.TRUE.equals(userDetails.getUser().getMustChangePassword())) {
                response.sendRedirect("/change-password?firstLogin=true");
                return false;
            }
        }
        return true;
    }
}
'@

Write-ProjectFile "$pkgPath\config\WebMvcConfig.java" @'
package vn.qnu.edu.thietbiqnu.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.*;
import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final FirstLoginInterceptor firstLoginInterceptor;

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(firstLoginInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/login", "/css/**", "/js/**", "/images/**", "/uploads/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + uploadPath + "/");
    }
}
'@

Write-ProjectFile "$pkgPath\config\DataInitializer.java" @'
package vn.qnu.edu.thietbiqnu.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import vn.qnu.edu.thietbiqnu.entity.*;
import vn.qnu.edu.thietbiqnu.entity.enums.*;
import vn.qnu.edu.thietbiqnu.repository.*;
import java.time.LocalTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final ShiftConfigRepository shiftConfigRepository;
    private final CategoryRepository categoryRepository;
    private final RoomRepository roomRepository;
    private final DeviceRepository deviceRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (roleRepository.count() > 0) return;

        Role rAdmin = roleRepository.save(Role.builder().roleName(RoleName.ADMIN).build());
        Role rStore = roleRepository.save(Role.builder().roleName(RoleName.STOREKEEPER).build());
        Role rTech  = roleRepository.save(Role.builder().roleName(RoleName.TECHNICIAN).build());
        Role rUser  = roleRepository.save(Role.builder().roleName(RoleName.USER).build());

        String defaultHash = passwordEncoder.encode("123456");
        userRepository.saveAll(List.of(
            User.builder().userCode("admin").fullName("Ban Quản Lý Hệ Thống").email("admin@qnu.edu.vn").passwordHash(defaultHash).userType("STAFF").role(rAdmin).build(),
            User.builder().userCode("CB001").fullName("Trần Văn Kho").email("kho.tv@qnu.edu.vn").passwordHash(defaultHash).userType("STAFF").role(rStore).build(),
            User.builder().userCode("KTV001").fullName("Nguyễn Văn Kỹ Thuật").email("ktv.nv@qnu.edu.vn").passwordHash(defaultHash).userType("STAFF").role(rTech).build(),
            User.builder().userCode("QNU0123").fullName("TS. Đinh Thị Mỹ Cảnh").email("canh.dtm@qnu.edu.vn").passwordHash(defaultHash).userType("LECTURER").role(rUser).build(),
            User.builder().userCode("4651050032").fullName("Long Quốc Cường").email("4651050032@st.qnu.edu.vn").passwordHash(defaultHash).userType("STUDENT").role(rUser).build()
        ));

        shiftConfigRepository.saveAll(List.of(
            ShiftConfig.builder().shiftName("Ca Sáng").startTime(LocalTime.of(6, 0)).endTime(LocalTime.of(11, 50)).build(),
            ShiftConfig.builder().shiftName("Ca Chiều").startTime(LocalTime.of(12, 0)).endTime(LocalTime.of(17, 50)).build(),
            ShiftConfig.builder().shiftName("Ca Tối").startTime(LocalTime.of(18, 0)).endTime(LocalTime.of(22, 0)).build()
        ));

        Category cPrj = categoryRepository.save(Category.builder().categoryName("Máy chiếu").groupType(GroupType.FIXED).build());
        Category cTv  = categoryRepository.save(Category.builder().categoryName("Smart TV").groupType(GroupType.FIXED).build());
        Category cPc  = categoryRepository.save(Category.builder().categoryName("PC Phòng Lab").groupType(GroupType.FIXED).build());
        Category cMic = categoryRepository.save(Category.builder().categoryName("Micro không dây").groupType(GroupType.ROTATING).build());
        Category cRem = categoryRepository.save(Category.builder().categoryName("Remote Máy chiếu / TV").groupType(GroupType.ROTATING).build());
        Category cIot = categoryRepository.save(Category.builder().categoryName("Bộ Kit thực hành IoT").groupType(GroupType.ROTATING).build());

        Room r301 = roomRepository.save(Room.builder().roomName("A2-301").building("Nhà A2").roomType("Phòng học lý thuyết").build());
        Room r302 = roomRepository.save(Room.builder().roomName("A2-302").building("Nhà A2").roomType("Phòng học lý thuyết").build());
        roomRepository.save(Room.builder().roomName("A2-304").building("Nhà A2").roomType("Phòng học lý thuyết").build());
        Room rLab = roomRepository.save(Room.builder().roomName("A4-101").building("Nhà A4").roomType("Phòng máy Lab").build());

        deviceRepository.saveAll(List.of(
            Device.builder().deviceId("DEV-PRJ-001").deviceName("Máy chiếu Panasonic PT-LB385").specifications("Full HD, 4000 Lumens, HDMI/VGA").status(DeviceStatus.Ready).category(cPrj).room(r301).build(),
            Device.builder().deviceId("DEV-TV-001").deviceName("Smart TV Sony Bravia 65 inch").specifications("4K UHD, HDMI, Kết nối không dây").status(DeviceStatus.Ready).category(cTv).room(r302).build(),
            Device.builder().deviceId("DEV-PC-001").deviceName("Dàn PC Lab Core i7-13700").specifications("RAM 32GB, SSD 512GB, Màn hình 24 inch").status(DeviceStatus.Ready).category(cPc).room(rLab).build(),
            Device.builder().deviceId("DEV-MIC-001").deviceName("Micro không dây JBL VM200").specifications("2 tay mic UHF, kèm bộ thu sóng A2-301").status(DeviceStatus.Ready).category(cMic).room(r301).build(),
            Device.builder().deviceId("DEV-REM-001").deviceName("Remote Máy chiếu Panasonic A2-301").specifications("Điều khiển hồng ngoại chính hãng").status(DeviceStatus.Ready).category(cRem).room(r301).build(),
            Device.builder().deviceId("DEV-IOT-001").deviceName("Bộ Kit thực hành ESP32 & Cảm biến").specifications("ESP32-S3, Breadboard, 15 module cảm biến").status(DeviceStatus.Ready).category(cIot).room(rLab).build()
        ));
    }
}
'@

# 7. Controller + Views
Write-ProjectFile "$pkgPath\controller\AuthController.java" @'
package vn.qnu.edu.thietbiqnu.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import vn.qnu.edu.thietbiqnu.entity.User;
import vn.qnu.edu.thietbiqnu.repository.UserRepository;
import vn.qnu.edu.thietbiqnu.security.CustomUserDetails;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/")
    public String home(@AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) return "redirect:/login";
        return switch (principal.getUser().getRole().getRoleName()) {
            case ADMIN -> "redirect:/admin/dashboard";
            case STOREKEEPER -> "redirect:/storekeeper/scanner";
            case TECHNICIAN -> "redirect:/technician/dashboard";
            case USER -> "redirect:/user/dashboard";
        };
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/change-password")
    public String changePasswordPage(@RequestParam(required = false) Boolean firstLogin, Model model) {
        model.addAttribute("firstLogin", Boolean.TRUE.equals(firstLogin));
        return "change-password";
    }

    @PostMapping("/change-password")
    public String processChangePassword(@AuthenticationPrincipal CustomUserDetails principal,
                                        @RequestParam String oldPassword,
                                        @RequestParam String newPassword,
                                        @RequestParam String confirmPassword,
                                        Model model) {
        User user = userRepository.findById(principal.getUser().getUserId()).orElseThrow();
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            model.addAttribute("error", "Mật khẩu cũ không chính xác.");
            return "change-password";
        }
        if (newPassword.length() < 6 || !newPassword.equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu mới phải từ 6 ký tự và trùng khớp xác nhận.");
            return "change-password";
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        userRepository.save(user);
        principal.getUser().setMustChangePassword(false);
        return "redirect:/?pwdChanged=true";
    }

    @GetMapping("/user/dashboard")
    public String userDashboard(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        model.addAttribute("user", p.getUser());
        model.addAttribute("roleTitle", "Sinh viên / Giảng viên");
        return "dashboard-shell";
    }

    @GetMapping("/storekeeper/scanner")
    public String storekeeperScanner(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        model.addAttribute("user", p.getUser());
        model.addAttribute("roleTitle", "Cán bộ quản lý thiết bị");
        return "dashboard-shell";
    }

    @GetMapping("/technician/dashboard")
    public String technicianDashboard(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        model.addAttribute("user", p.getUser());
        model.addAttribute("roleTitle", "Kỹ thuật viên phòng học");
        return "dashboard-shell";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(@AuthenticationPrincipal CustomUserDetails p, Model model) {
        model.addAttribute("user", p.getUser());
        model.addAttribute("roleTitle", "Ban quản lý (Admin)");
        return "dashboard-shell";
    }
}
'@

Write-ProjectFile "src\main\resources\templates\login.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>ThietBiQNU — Đăng nhập hệ thống</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light d-flex align-items-center min-vh-100">
<div class="container">
    <div class="row justify-content-center">
        <div class="col-md-5 col-lg-4">
            <div class="card shadow-sm border-0 rounded-4">
                <div class="card-body p-4">
                    <div class="text-center mb-4">
                        <h3 class="fw-bold text-primary mb-1">ThietBiQNU</h3>
                        <p class="text-muted small mb-0">Quản lý thiết bị phòng học QNU</p>
                    </div>

                    <div th:if="${param.error != null and param.error[0] == 'locked'}" class="alert alert-danger py-2 small">
                        Tài khoản đã bị tạm khóa, vui lòng liên hệ Ban quản lý.
                    </div>
                    <div th:if="${param.error != null and param.error[0] != 'locked'}" class="alert alert-danger py-2 small">
                        Mã tài khoản hoặc mật khẩu không chính xác.
                    </div>
                    <div th:if="${param.logout}" class="alert alert-success py-2 small">
                        Đã đăng xuất khỏi hệ thống.
                    </div>

                    <form th:action="@{/login}" method="post">
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Mã tài khoản (MSV / MGV / Mã CB)</label>
                            <input type="text" name="userCode" class="form-control" placeholder="VD: 4651050032" required autofocus>
                        </div>
                        <div class="mb-3">
                            <label class="form-label fw-semibold">Mật khẩu</label>
                            <input type="password" name="password" class="form-control" placeholder="Nhập mật khẩu" required>
                        </div>
                        <button type="submit" class="btn btn-primary w-100 fw-semibold py-2">Đăng nhập</button>
                    </form>

                    <div class="text-center mt-3">
                        <span class="text-muted small">Quên mật khẩu? Vui lòng liên hệ Ban quản lý để cấp lại.</span>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>
</body>
</html>
'@

Write-ProjectFile "src\main\resources\templates\change-password.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>ThietBiQNU — Đổi mật khẩu</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light d-flex align-items-center min-vh-100">
<div class="container">
    <div class="row justify-content-center">
        <div class="col-md-5 col-lg-4">
            <div class="card shadow-sm border-0 rounded-4">
                <div class="card-body p-4">
                    <h4 class="fw-bold text-primary mb-2">Đổi mật khẩu</h4>
                    <p th:if="${firstLogin}" class="text-warning small fw-semibold">
                        Đây là lần đăng nhập đầu tiên. Vui lòng đổi mật khẩu để tiếp tục sử dụng hệ thống.
                    </p>
                    <div th:if="${error}" th:text="${error}" class="alert alert-danger py-2 small"></div>

                    <form th:action="@{/change-password}" method="post">
                        <div class="mb-3">
                            <label class="form-label small fw-semibold">Mật khẩu hiện tại</label>
                            <input type="password" name="oldPassword" class="form-control" required>
                        </div>
                        <div class="mb-3">
                            <label class="form-label small fw-semibold">Mật khẩu mới (tối thiểu 6 ký tự)</label>
                            <input type="password" name="newPassword" class="form-control" required>
                        </div>
                        <div class="mb-3">
                            <label class="form-label small fw-semibold">Xác nhận mật khẩu mới</label>
                            <input type="password" name="confirmPassword" class="form-control" required>
                        </div>
                        <button type="submit" class="btn btn-primary w-100 fw-semibold">Lưu mật khẩu mới</button>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>
</body>
</html>
'@

Write-ProjectFile "src\main\resources\templates\dashboard-shell.html" @'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org" lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>ThietBiQNU — Bảng điều khiển</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light">
<nav class="navbar navbar-dark bg-primary px-3">
    <span class="navbar-brand fw-bold">ThietBiQNU</span>
    <div class="d-flex align-items-center gap-2">
        <a th:href="@{/change-password}" class="btn btn-sm btn-outline-light">Đổi mật khẩu</a>
        <form th:action="@{/logout}" method="post" class="m-0">
            <button type="submit" class="btn btn-sm btn-light text-primary fw-semibold">Đăng xuất</button>
        </form>
    </div>
</nav>
<div class="container py-4">
    <div class="card border-0 shadow-sm rounded-4 p-4">
        <h5 class="fw-bold mb-1" th:text="'Xin chào, ' + ${user.fullName} + ' (' + ${user.userCode} + ')'"></h5>
        <p class="text-muted mb-0">Vai trò hiện tại: <span class="badge bg-primary" th:text="${roleTitle}"></span></p>
        <hr>
        <p class="text-success mb-0">Dự án ThietBiQNU (Spring Boot 4.2 + MySQL 8.4) đã khởi tạo 9 bảng và kết nối CSDL thành công.</p>
    </div>
</div>
</body>
</html>
'@

Write-Host "`n>>> HOAN TAT SINH CODE PHASE 1 CHO THIETBIQNU! <<<" -ForegroundColor Cyan