# Community 5

> 50 nodes · cohesion 0.11

## Key Concepts

- **.borrowDeviceAt()** (32 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.getDeviceId()** (25 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/Device.java`
- **.reportFixedDeviceIncident()** (24 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- **.inspectDeviceForCounter()** (22 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.broadcast()** (20 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/SseService.java`
- **.findByIdForUpdate()** (17 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/DeviceRepository.java`
- **.updateDevice()** (17 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- **.lookupDevice()** (16 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/controller/UserPortalController.java`
- **.resolveIncident()** (16 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- **.anhHopLeDuocChapNhan()** (16 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceImageValidationTests.java`
- **.getRoom()** (14 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/Device.java`
- **.getStatus()** (14 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/Device.java`
- **.getRoomName()** (14 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/Room.java`
- **.withdrawIncident()** (14 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- **.createDevice()** (13 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- **.disposeLostDevice()** (13 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- **.exportDeviceQrPdf()** (13 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- **.sendIncidentAlert()** (13 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/TelegramService.java`
- **.rejectDisposeAndReinspect()** (12 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- **.duLieuKhongPhaiAnhBiTuChoi()** (11 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceImageValidationTests.java`
- **.getCategory()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/Device.java`
- **.disposeDevice()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- **.extractDeviceId()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- **.sendReinspectionAlert()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/TelegramService.java`
- **.cannotChangeDeviceCategoryOrRoomWhileInUseOrUnderInspection()** (10 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- *... and 25 more nodes in this community*

## Relationships

- [Community 0](Community_0.md) (37 shared connections)
- [Community 11](Community_11.md) (35 shared connections)
- [Community 2](Community_2.md) (21 shared connections)
- [Community 15](Community_15.md) (19 shared connections)
- [Community 28](Community_28.md) (16 shared connections)
- [Community 34](Community_34.md) (10 shared connections)
- [Community 8](Community_8.md) (9 shared connections)
- [Community 7](Community_7.md) (9 shared connections)
- [Community 30](Community_30.md) (9 shared connections)
- [Community 1](Community_1.md) (8 shared connections)
- [Community 32](Community_32.md) (7 shared connections)
- [Community 46](Community_46.md) (6 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/controller/UserPortalController.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/Category.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/Device.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/Room.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/ShiftConfig.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/BorrowTicketRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/DeviceRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/IncidentTicketRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/QrCodeService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/SseService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/TelegramService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/service/IncidentServiceImageValidationTests.java`

## Audit Trail

- EXTRACTED: 110 (31%)
- INFERRED: 241 (69%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*