# Community 12

> 22 nodes · cohesion 0.16

## Key Concepts

- **UserRepository** (80 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **UserService** (34 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.importUsersFromFile()** (20 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.reportsMissingColumnsInvalidUserTypeAndDuplicateCodes()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/UserServiceImportTests.java`
- **.generateUniqueQrToken()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.findAllByEmailInIgnoreCase()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.findAllByUserCodeInIgnoreCase()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.ImageRetentionService()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionService.java`
- **.findUsersWithMissingQrToken()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.backfillQrTokens()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.generateQrToken()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.readCsvRows()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.validateUserFields()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.malformedCsvIsRejectedBeforeAnyUserIsSaved()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/UserServiceImportTests.java`
- **.readXlsxRows()** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **jakarta.annotation.PostConstruct** (2 connections)
- **.existsByQrToken()** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.generateSampleImportCsv()** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.generateSampleImportXlsx()** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **ImportResult** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **.normalizeUserType()** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- **Pattern** (1 connections)

## Relationships

- [Community 0](Community_0.md) (15 shared connections)
- [Community 16](Community_16.md) (15 shared connections)
- [Community 7](Community_7.md) (14 shared connections)
- [Community 9](Community_9.md) (12 shared connections)
- [Community 26](Community_26.md) (9 shared connections)
- [Community 1](Community_1.md) (8 shared connections)
- [Community 8](Community_8.md) (6 shared connections)
- [Community 19](Community_19.md) (5 shared connections)
- [Community 2](Community_2.md) (4 shared connections)
- [Community 13](Community_13.md) (4 shared connections)
- [Community 4](Community_4.md) (4 shared connections)
- [Community 15](Community_15.md) (4 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/UserService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/UserServiceImportTests.java`

## Audit Trail

- EXTRACTED: 148 (89%)
- INFERRED: 18 (11%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*