# Community 15

> 20 nodes · cohesion 0.21

## Key Concepts

- **org.springframework.transaction.annotation.Transactional** (94 connections)
- **.findByUserCode()** (68 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.requestReset()** (19 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **.resetPassword()** (13 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **.resetPassword_validToken()** (9 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- **.sha256Hex()** (8 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **.resetPassword_expiredToken()** (7 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- **.resetPassword_tokenReuse()** (6 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- **.requestResetForExistingUserDoesNotSendWhenSmtpNotConfigured()** (6 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/PasswordResetServiceSmtpNotConfiguredTests.java`
- **.findByEmailIgnoreCase()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.forgotPassword_adminLocked_noToken()** (5 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- **.taiKhongTonTaiKhongDangKyDongBoGoiMail()** (5 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/PasswordResetServiceCommitEmailTests.java`
- **.getResetTokenHash()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.forgotPassword_cooldown60s_oneEmail()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- **.rateLimit_exceeded()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- **.afterCommit()** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **TransactionSynchronization** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **Override** (2 connections)
- **TransactionSynchronization** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **.afterCommit()** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`

## Relationships

- [Community 7](Community_7.md) (27 shared connections)
- [Community 11](Community_11.md) (19 shared connections)
- [Community 5](Community_5.md) (19 shared connections)
- [Community 1](Community_1.md) (13 shared connections)
- [Community 0](Community_0.md) (12 shared connections)
- [Community 2](Community_2.md) (10 shared connections)
- [Community 13](Community_13.md) (9 shared connections)
- [Community 4](Community_4.md) (7 shared connections)
- [Community 45](Community_45.md) (6 shared connections)
- [Community 39](Community_39.md) (6 shared connections)
- [Community 32](Community_32.md) (5 shared connections)
- [Community 31](Community_31.md) (5 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/PasswordResetTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/PasswordResetServiceCommitEmailTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/PasswordResetServiceSmtpNotConfiguredTests.java`

## Audit Trail

- EXTRACTED: 135 (59%)
- INFERRED: 95 (41%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*