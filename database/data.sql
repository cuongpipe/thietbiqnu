-- Active: 1793794551290@@127.0.0.1@3306@thietbiqnu
-- Dữ liệu khởi tạo ban đầu cho Hệ thống Quản lý Thiết bị Phòng học QNU
-- Mật khẩu mặc định của tất cả tài khoản mẫu theo quy ước: QNU@[UserCode] (đã băm BCrypt)
USE `thietbiqnu`;

-- 1. Vai trò phân quyền (04 vai trò)
INSERT INTO `Roles` (`RoleId`, `RoleName`) VALUES
    (1, 'ADMIN'),
    (2, 'STOREKEEPER'),
    (3, 'TECHNICIAN'),
    (4, 'USER');

-- 2. Tài khoản mẫu cho 04 vai trò
INSERT INTO `Users` (`UserId`, `UserCode`, `FullName`, `Email`, `PasswordHash`, 
`UserType`, `PenaltyCount`, `IsBorrowLocked`, `IsAdminLocked`, `MustChangePassword`, `QrToken`, `RoleId`, `CreatedAt`) VALUES
    (1, 'ADMIN01', 'Ban Quản Lý Hệ Thống', 'admin@qnu.edu.vn', '$2a$10$8UbkkVCzWXp2RJhtA/A05uplJgMo4kI12wQePeq9UIrMf/loDvLjW', NULL, 0, b'0', b'0', b'0', 'AB23CD45', 1, NOW()),
    (2, 'KHO01', 'Cán Bộ Trực Kho', 'kho@qnu.edu.vn', '$2a$10$rcVEqtNBeYLVV2Wdv6ptoOGln.mgab8exDZMKLetW22jFishQw5Yu', NULL, 0, b'0', b'0', b'0', 'K7H2Q3K4', 2, NOW()),
    (3, 'KTV01', 'Nguyễn Văn Kỹ Thuật', 'ktv@qnu.edu.vn', '$2a$10$14A8hL1s4bo1TTceojKDL.rEHCczEY9fP9/8N99EVNECKunbSrkVS', NULL, 0, b'0', b'0', b'0', 'T7E2C3H4', 3, NOW()),
    (4, '4651050032', 'Long Quốc Cường', 'cuong4651050032@st.qnu.edu.vn', '$2a$10$K428T4SlVxJFQrZZFlbvIOTcKJiNSqgoGnpnhJHu3fsTKzFTHfvn.', 'Student', 0, b'0', b'0', b'0', 'N6W5D6G5ZTN9', 4, NOW()),
    (5, 'QNU0123', 'TS. Đinh Thị Mỹ Cảnh', 'canhdinh@qnu.edu.vn', '$2a$10$3Ls/Q1eLV4I3mlzi3usWUe.mpjPVnhTlEMKkJwHEQBewcwzsPvKnS', 'Lecturer', 0, b'0', b'0', b'0', 'QKVPEHYC2WGW', 4, NOW()),
    (6, '4651050099', 'Nguyễn Văn Tân (Đổi MK lần đầu)', '4651050099@st.qnu.edu.vn', '$2a$10$pD9okexngC3Bz13VRV88Ne3cD4dBv6NRhoLZKZinec6iHqgqyHFGG', 'Student', 0, b'0', b'0', b'1', 'HK28YMZVTFS2', 4, NOW()),
    (7, '4651050088', 'Trần Thị Khóa (Bị khóa Admin)', '4651050088@st.qnu.edu.vn', '$2a$10$yB/di8s/068oPPP0fULdU.cPdljhW0PRgJKSvsaVuTnHP8LgS0RZi', 'Student', 0, b'0', b'1', b'0', '75TQDB7AWHSS', 4, NOW());

-- 3. Cấu hình 03 ca học mặc định (BR-01, BR-09)
INSERT INTO `ShiftConfigs` (`ShiftId`, `ShiftName`, `StartTime`, `EndTime`) VALUES
    (1, 'Ca Sáng', '06:00:00', '11:50:00'),
    (2, 'Ca Chiều', '12:00:00', '17:50:00'),
    (3, 'Ca Tối', '18:00:00', '22:00:00');

-- 4. Danh mục phòng học & Kho trực
INSERT INTO `Rooms` (`RoomId`, `RoomName`, `Building`, `RoomType`) VALUES
    (1, 'A2-301', 'Nhà A2', 'Lý thuyết'),
    (2, 'A2-302', 'Nhà A2', 'Lý thuyết'),
    (3, 'A2-304', 'Nhà A2', 'Lý thuyết'),
    (4, 'A4-101', 'Nhà A4', 'Phòng Lab'),
    (5, 'KHO-TRUC', 'Nhà A2', 'Kho trực');

-- 5. Danh mục loại thiết bị (FIXED & ROTATING)
INSERT INTO `Categories` (`CategoryId`, `CategoryName`, `GroupType`) VALUES
    (1, 'Máy chiếu', 'FIXED'),
    (2, 'Tivi', 'FIXED'),
    (3, 'PC Lab', 'FIXED'),
    (4, 'Micro không dây', 'ROTATING'),
    (5, 'Remote máy chiếu', 'ROTATING'),
    (6, 'Bộ Kit IoT', 'ROTATING');

-- 6. Danh sách thiết bị mẫu
INSERT INTO `Devices` (`DeviceId`, `DeviceName`, `Specifications`, `QRCodePath`, `Status`, `CategoryId`, `RoomId`, `CreatedAt`) VALUES
    ('DEV-PRJ-002', 'Máy chiếu Panasonic PT-LB385', 'Full HD, 4000 Lumens, HDMI/VGA', 'DEV-PRJ-002', 'Ready', 1, 1, NOW()),
    ('DEV-TV-001', 'Smart TV Samsung 65 inch', '4K UHD, HDMI/Wi-Fi', 'DEV-TV-001', 'Ready', 2, 2, NOW()),
    ('DEV-PC-005', 'PC Lab Dell OptiPlex 7010', 'Core i7-13700, 16GB RAM, 512GB SSD', 'DEV-PC-005', 'Ready', 3, 4, NOW()),
    ('DEV-MIC-01', 'Micro không dây JBL', 'UHF không dây, 2 tay mic, pin AA', 'DEV-MIC-01', 'Ready', 4, 1, NOW()),
    ('DEV-REM-02', 'Remote Máy chiếu Panasonic', 'Điều khiển hồng ngoại chính hãng', 'DEV-REM-02', 'Ready', 5, 2, NOW()),
    ('DEV-KIT-01', 'Kit Thực Hành IoT ESP32', 'ESP32-S3, cảm biến DHT22, Breadboard', 'DEV-KIT-01', 'Ready', 6, 4, NOW());
