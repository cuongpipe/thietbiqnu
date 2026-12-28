# Community 7

> 39 nodes · cohesion 0.10

## Key Concepts

- **User** (130 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.getUserCode()** (32 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.updateUser()** (16 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.loadUserByUsername()** (14 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsService.java`
- **CustomUserDetailsService** (11 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsService.java`
- **.toggleAdminLock()** (9 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.isAdminLocked()** (8 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.adminLockedAccountIsAccountLocked()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsServiceTests.java`
- **.loginAttemptLockedAccountIsAccountLocked()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsServiceTests.java`
- **.unlockedAccountIsNotAccountLocked()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsServiceTests.java`
- **.getRoleName()** (7 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/Role.java`
- **.getEmail()** (7 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.isMustChangePassword()** (7 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.changePassword()** (7 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/AuthService.java`
- **.getRole()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.sendResetEmail()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **.getPasswordHash()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.findPenaltyAccountsByKeyword()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.searchUsers()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.findPenaltyAccounts()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.isTokenValid()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- **.belongsToUser()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/SessionRevocationService.java`
- **.matchesAccount()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/SessionRevocationService.java`
- **.getById()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.searchUsers()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- *... and 14 more nodes in this community*

## Relationships

- [Community 15](Community_15.md) (27 shared connections)
- [Community 0](Community_0.md) (21 shared connections)
- [Community 11](Community_11.md) (17 shared connections)
- [Community 12](Community_12.md) (14 shared connections)
- [Community 16](Community_16.md) (12 shared connections)
- [Community 32](Community_32.md) (9 shared connections)
- [Community 2](Community_2.md) (9 shared connections)
- [Community 5](Community_5.md) (9 shared connections)
- [Community 10](Community_10.md) (8 shared connections)
- [Community 26](Community_26.md) (8 shared connections)
- [Community 13](Community_13.md) (7 shared connections)
- [Community 8](Community_8.md) (6 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/entity/Role.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/AuthService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/PasswordResetService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/SessionRevocationService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/CustomUserDetailsServiceTests.java`

## Audit Trail

- EXTRACTED: 194 (65%)
- INFERRED: 103 (35%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*