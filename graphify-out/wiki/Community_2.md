# Community 2

> 67 nodes · cohesion 0.06

## Key Concepts

- **IncidentTicket** (62 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`
- **IncidentTicketRepository** (38 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/IncidentTicketRepository.java`
- **.returnIncidentToPending()** (17 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- **IncidentImageService.java** (16 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentImageService.java`
- **ImageRetentionService** (15 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionService.java`
- **.seedOldAndCurrent()** (13 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionServiceIntegrationTests.java`
- **.findByIdForUpdate()** (12 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/IncidentTicketRepository.java`
- **IncidentImageService** (12 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentImageService.java`
- **.getImage()** (12 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentImageService.java`
- **.returnIncidentToPendingChangesStatusAndClearsTechnician()** (12 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`
- **.returnIncidentToPendingStoresAuditLogWithPreviousTechnician()** (11 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`
- **org.junit.jupiter.api.BeforeEach** (10 connections)
- **.cleanOldImages()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionService.java`
- **.takeOverIncident()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- **.getDevice()** (9 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`
- **.getImagePath()** (9 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`
- **IncidentImageServiceTests** (9 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentImageServiceTests.java`
- **.newSvc()** (9 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`
- **.returnIncidentToPendingRejectsNonProcessingStatus()** (9 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`
- **.getStatus()** (8 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`
- **.returnIncidentToPendingBroadcastDoesNotLeakPreviousTechnician()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`
- **.uc09AndUc11DeviceLifecycleAndQrPdfExport()** (8 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.xoaAnhCuDatPathNull()** (7 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionServiceIntegrationTests.java`
- **IncidentServiceReturnToPendingTests** (7 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`
- **.duongBiDuongKeoDuocGanLaiLoiGiuNguyenDuong()** (6 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionServiceIntegrationTests.java`
- *... and 42 more nodes in this community*

## Relationships

- [Community 0](Community_0.md) (25 shared connections)
- [Community 6](Community_6.md) (21 shared connections)
- [Community 5](Community_5.md) (21 shared connections)
- [Community 1](Community_1.md) (14 shared connections)
- [Community 30](Community_30.md) (12 shared connections)
- [Community 13](Community_13.md) (12 shared connections)
- [Community 10](Community_10.md) (10 shared connections)
- [Community 15](Community_15.md) (10 shared connections)
- [Community 7](Community_7.md) (9 shared connections)
- [Community 38](Community_38.md) (8 shared connections)
- [Community 4](Community_4.md) (7 shared connections)
- [Community 9](Community_9.md) (7 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/entity/AuditLog.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/IncidentTicketRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentImageService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/controller/ErrorHandlingTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/repository/AuditLogPaginationRegressionTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/ImageRetentionServiceIntegrationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentImageServiceTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceImageValidationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceReturnToPendingTests.java`

## Audit Trail

- EXTRACTED: 239 (74%)
- INFERRED: 82 (26%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*