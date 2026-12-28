# Community 13

> 22 nodes · cohesion 0.19

## Key Concepts

- **org.junit.jupiter.api.Test** (161 connections)
- **QrTokenTests** (25 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.parseUserQr()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- **.makeUser()** (10 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.borrowDeviceAt_WrongToken_throws()** (7 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.getAccountQrContent()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.accountQrContent_NewFormat_includesToken()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.accountQrContent_NullToken_legacyFormat()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.inspectUserForCounter_CorrectToken_succeeds()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.inspectUserForCounter_MissingTokenOnTokenizedUser_throws()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.inspectUserForCounter_TokenizedFormat_OnNullTokenUser_succeeds()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.inspectUserForCounter_WrongToken_throws()** (4 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **UserQr** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- **.generateQrToken_EightChars_alphanumeric()** (3 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.parseUserQr_BlankInput_throws()** (3 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.parseUserQr_InvalidPrefix_throws()** (3 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.parseUserQr_NewFormat_returnsUserCodeAndToken()** (3 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.parseUserQr_OldFormatWithoutToken_returnsNullToken()** (3 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.parseUserQr_UrlWithPath_extractsLastSegment()** (3 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`
- **.isQrToken()** (2 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- **.soPixelDuocTinhTheoKieuLongKhongTran()** (2 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceImageValidationTests.java`
- **.uc01LookupSupportsRawIdAndUrlAndHidesDisposed()** (2 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`

## Relationships

- [Community 8](Community_8.md) (12 shared connections)
- [Community 2](Community_2.md) (12 shared connections)
- [Community 4](Community_4.md) (11 shared connections)
- [Community 16](Community_16.md) (10 shared connections)
- [Community 15](Community_15.md) (9 shared connections)
- [Community 24](Community_24.md) (9 shared connections)
- [Community 9](Community_9.md) (8 shared connections)
- [Community 35](Community_35.md) (7 shared connections)
- [Community 7](Community_7.md) (7 shared connections)
- [Community 30](Community_30.md) (7 shared connections)
- [Community 32](Community_32.md) (7 shared connections)
- [Community 5](Community_5.md) (6 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceImageValidationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/QrTokenTests.java`

## Audit Trail

- EXTRACTED: 207 (93%)
- INFERRED: 16 (7%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*