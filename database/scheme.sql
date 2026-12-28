-- Active: 1793794551290@@127.0.0.1@3306@thietbiqnu
-- Khởi tạo CSDL và 09 bảng quan hệ cho Hệ thống Quản lý Thiết bị Phòng học QNU
CREATE DATABASE IF NOT EXISTS `thietbiqnu`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `thietbiqnu`;

-- 1. Bảng Roles (Phân quyền 04 vai trò)
CREATE TABLE IF NOT EXISTS `Roles` (
    `RoleId` INT NOT NULL AUTO_INCREMENT,
    `RoleName` VARCHAR(50) NOT NULL,
    PRIMARY KEY (`RoleId`),
    UNIQUE KEY `UK_Roles_RoleName` (`RoleName`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bảng Users (Tài khoản người dùng, 3-Strike, khóa hành chính và ép đổi mật khẩu lần đầu)
CREATE TABLE IF NOT EXISTS `Users` (
    `UserId` INT NOT NULL AUTO_INCREMENT,
    `UserCode` VARCHAR(50) NOT NULL,
    `FullName` VARCHAR(100) NOT NULL,
    `Email` VARCHAR(100) NOT NULL,
    `PasswordHash` VARCHAR(255) NOT NULL,
    `UserType` VARCHAR(20) NULL,
    `PenaltyCount` INT NOT NULL DEFAULT 0,
    `IsBorrowLocked` BIT(1) NOT NULL DEFAULT b'0',
    `IsAdminLocked` BIT(1) NOT NULL DEFAULT b'0',
    `MustChangePassword` BIT(1) NOT NULL DEFAULT b'0',
    `ResetTokenHash` VARCHAR(64) NULL,
    `ResetTokenExpiry` DATETIME NULL,
    `QrToken` VARCHAR(32) NULL,
    `RoleId` INT NOT NULL,
    `CreatedAt` DATETIME(6) NOT NULL,
    PRIMARY KEY (`UserId`),
    UNIQUE KEY `UK_Users_UserCode` (`UserCode`),
    UNIQUE KEY `UK_Users_Email` (`Email`),
    UNIQUE KEY `UK_Users_QrToken` (`QrToken`),
    CONSTRAINT `FK_Users_Roles` FOREIGN KEY (`RoleId`) REFERENCES `Roles` (`RoleId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bảng Categories (Loại thiết bị: FIXED / ROTATING)
CREATE TABLE IF NOT EXISTS `Categories` (
    `CategoryId` INT NOT NULL AUTO_INCREMENT,
    `CategoryName` VARCHAR(100) NOT NULL,
    `GroupType` VARCHAR(50) NOT NULL,
    PRIMARY KEY (`CategoryId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bảng Rooms (Phòng học lý thuyết, phòng Lab và Kho trực)
CREATE TABLE IF NOT EXISTS `Rooms` (
    `RoomId` INT NOT NULL AUTO_INCREMENT,
    `RoomName` VARCHAR(50) NOT NULL,
    `Building` VARCHAR(50) NOT NULL,
    `RoomType` VARCHAR(50) NOT NULL,
    PRIMARY KEY (`RoomId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bảng Devices (Thiết bị phòng học, sử dụng DeviceId làm khóa chính và mã QR định danh)
CREATE TABLE IF NOT EXISTS `Devices` (
    `DeviceId` VARCHAR(50) NOT NULL,
    `DeviceName` VARCHAR(150) NOT NULL,
    `Specifications` VARCHAR(500) NULL,
    `QRCodePath` VARCHAR(255) NULL,
    `Status` VARCHAR(50) NOT NULL DEFAULT 'Ready',
    `CategoryId` INT NOT NULL,
    `RoomId` INT NOT NULL,
    `CreatedAt` DATETIME(6) NOT NULL,
    PRIMARY KEY (`DeviceId`),
    CONSTRAINT `FK_Devices_Categories` FOREIGN KEY (`CategoryId`) REFERENCES `Categories` (`CategoryId`),
    CONSTRAINT `FK_Devices_Rooms` FOREIGN KEY (`RoomId`) REFERENCES `Rooms` (`RoomId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Bảng ShiftConfigs (Cấu hình khung giờ các ca học và mốc chốt ca)
CREATE TABLE IF NOT EXISTS `ShiftConfigs` (
    `ShiftId` INT NOT NULL AUTO_INCREMENT,
    `ShiftName` VARCHAR(50) NOT NULL,
    `StartTime` TIME NOT NULL,
    `EndTime` TIME NOT NULL,
    PRIMARY KEY (`ShiftId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Bảng BorrowTickets (Phiếu mượn - trả thiết bị luân chuyển theo ca học)
CREATE TABLE IF NOT EXISTS `BorrowTickets` (
    `TicketId` INT NOT NULL AUTO_INCREMENT,
    `BorrowerId` INT NOT NULL,
    `DeviceId` VARCHAR(50) NOT NULL,
    `RoomId` INT NOT NULL,
    `ShiftId` INT NOT NULL,
    `BorrowTime` DATETIME(6) NOT NULL,
    `DeadlineTime` DATETIME(6) NOT NULL,
    `ReturnTime` DATETIME(6) NULL,
    `Status` VARCHAR(50) NOT NULL DEFAULT 'Borrowing',
    `Notes` VARCHAR(500) NULL,
    PRIMARY KEY (`TicketId`),
    CONSTRAINT `FK_BorrowTickets_Users` FOREIGN KEY (`BorrowerId`) REFERENCES `Users` (`UserId`),
    CONSTRAINT `FK_BorrowTickets_Devices` FOREIGN KEY (`DeviceId`) REFERENCES `Devices` (`DeviceId`),
    CONSTRAINT `FK_BorrowTickets_Rooms` FOREIGN KEY (`RoomId`) REFERENCES `Rooms` (`RoomId`),
    CONSTRAINT `FK_BorrowTickets_ShiftConfigs` FOREIGN KEY (`ShiftId`) REFERENCES `ShiftConfigs` (`ShiftId`),
    INDEX `idx_borrow_tickets_status_deadline` (`Status`, `DeadlineTime`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Bảng IncidentTickets (Phiếu báo hỏng tại chỗ và ghi nhận hư hỏng lúc thu hồi)
CREATE TABLE IF NOT EXISTS `IncidentTickets` (
    `IncidentId` INT NOT NULL AUTO_INCREMENT,
    `ReporterId` INT NOT NULL,
    `DeviceId` VARCHAR(50) NOT NULL,
    `Description` VARCHAR(500) NOT NULL,
    `ImagePath` VARCHAR(500) NULL,
    `ReportTime` DATETIME(6) NOT NULL,
    `Status` VARCHAR(50) NOT NULL DEFAULT 'Pending',
    `TechnicianId` INT NULL,
    `AdminReviewNote` VARCHAR(500) NULL,
    `ResolutionNote` VARCHAR(500) NULL,
    `ResolvedTime` DATETIME(6) NULL,
    `ResolvedImagePath` VARCHAR(500) NULL,
    PRIMARY KEY (`IncidentId`),
    CONSTRAINT `FK_IncidentTickets_Reporter` FOREIGN KEY (`ReporterId`) REFERENCES `Users` (`UserId`),
    CONSTRAINT `FK_IncidentTickets_Device` FOREIGN KEY (`DeviceId`) REFERENCES `Devices` (`DeviceId`),
    CONSTRAINT `FK_IncidentTickets_Technician` FOREIGN KEY (`TechnicianId`) REFERENCES `Users` (`UserId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Bảng AuditLogs (Nhật ký đối soát thao tác người dùng và tác vụ ngầm @Scheduled)
CREATE TABLE IF NOT EXISTS `AuditLogs` (
    `LogId` INT NOT NULL AUTO_INCREMENT,
    `UserId` INT NULL,
    `Action` VARCHAR(100) NOT NULL,
    `Timestamp` DATETIME(6) NOT NULL,
    `Details` TEXT NOT NULL,
    PRIMARY KEY (`LogId`),
    CONSTRAINT `FK_AuditLogs_Users` FOREIGN KEY (`UserId`) REFERENCES `Users` (`UserId`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
