# Community 11

> 28 nodes · cohesion 0.18

## Key Concepts

- **.recordDamagedReturnAt()** (25 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- **.returnDeviceHealthyAt()** (23 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.findDeviceLost()** (23 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- **.markBorrowLost()** (19 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.unlock3StrikeAccount()** (17 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.getUserId()** (16 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.markOverdueTicketsAt()** (13 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.ch3BorrowReturnScheduledOverdueAnd3StrikeLifecycle()** (13 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.confirmBorrow()** (12 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/controller/StorekeeperBorrowController.java`
- **.dot3FindDeviceLostKeeps3StrikeLockWhenPenaltyCountGe3()** (12 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.getTicketId()** (11 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/BorrowTicket.java`
- **.unlock3StrikeBlockedWhenUnresolvedLostExists()** (11 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.isBorrowLocked()** (10 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.chBorrowLostAndFoundLifecycle()** (10 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.getPenaltyCount()** (9 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- **.findByIdForUpdate()** (9 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- **.unlock3StrikeSucceedsWhenNoUnresolvedLost()** (9 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.getStatus()** (8 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/BorrowTicket.java`
- **.getDeadlineTime()** (7 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/BorrowTicket.java`
- **.findByIdForUpdate()** (7 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/repository/BorrowTicketRepository.java`
- **.getBorrower()** (6 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/BorrowTicket.java`
- **.unlock3StrikeStillRejectsAdminLocked()** (6 connections) — `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`
- **.borrowDevice()** (5 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.scheduledMarkOverdue()** (4 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- **.getDevice()** (3 connections) — `src/main/java/vn/qnu/edu/thietbiqnu/entity/BorrowTicket.java`
- *... and 3 more nodes in this community*

## Relationships

- [Community 5](Community_5.md) (35 shared connections)
- [Community 1](Community_1.md) (23 shared connections)
- [Community 15](Community_15.md) (19 shared connections)
- [Community 0](Community_0.md) (17 shared connections)
- [Community 7](Community_7.md) (17 shared connections)
- [Community 30](Community_30.md) (13 shared connections)
- [Community 32](Community_32.md) (11 shared connections)
- [Community 34](Community_34.md) (7 shared connections)
- [Community 13](Community_13.md) (6 shared connections)
- [Community 16](Community_16.md) (4 shared connections)
- [Community 42](Community_42.md) (2 shared connections)
- [Community 28](Community_28.md) (2 shared connections)

## Source Files

- `src/main/java/vn/qnu/edu/thietbiqnu/controller/StorekeeperBorrowController.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/BorrowTicket.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/entity/User.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/BorrowTicketRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/BorrowService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/DeviceService.java`
- `src/main/java/vn/qnu/edu/thietbiqnu/service/IncidentService.java`
- `src/test/java/vn/qnu/edu/thietbiqnu/ThietbiqnuApplicationTests.java`

## Audit Trail

- EXTRACTED: 81 (36%)
- INFERRED: 147 (64%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*