# Community 17

> 20 nodes · cohesion 0.29

## Key Concepts

- **LoginAttemptService** (33 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.isLocked()** (20 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.recordFailure()** (20 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.failedCount()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.recordSuccess()** (8 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.dot2LockedUserCannotLoginEvenWithCorrectPassword()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.dot2FiveFailedPasswordsLocksFor15Minutes()** (7 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.getCurrentAttempt()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.isActivelyLocked()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.removeExpired()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.successfulLoginClearsFailureCountAndLock()** (6 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptServiceTests.java`
- **AttemptInfo** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.normalize()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.concurrentFailuresAreCountedWithoutLostUpdates()** (5 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptServiceTests.java`
- **.cleanupExpiredPeriodically()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.isExpired()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.isStorageSaturated()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.cleanupExpiredAttempts()** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.evictOldestUnlockedAttempt()** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- **.LoginAttemptService()** (1 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`

## Relationships

- [Community 27](Community_27.md) (15 shared connections)
- [Community 14](Community_14.md) (11 shared connections)
- [Community 18](Community_18.md) (6 shared connections)
- [Community 7](Community_7.md) (6 shared connections)
- [Community 26](Community_26.md) (4 shared connections)
- [Community 13](Community_13.md) (4 shared connections)
- [Community 6](Community_6.md) (3 shared connections)
- [Community 30](Community_30.md) (2 shared connections)
- [Community 4](Community_4.md) (1 shared connections)
- [Community 15](Community_15.md) (1 shared connections)
- [Community 16](Community_16.md) (1 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/LoginAttemptServiceTests.java`

## Audit Trail

- EXTRACTED: 69 (63%)
- INFERRED: 40 (37%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*