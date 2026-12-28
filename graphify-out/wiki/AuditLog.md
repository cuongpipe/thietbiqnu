# AuditLog

> God node · 70 connections · `src/main/java/vn/qnu/edu/thietbiqnu/entity/AuditLog.java`

**Community:** [Community 34](Community_34.md)

## Connections by Relation

### calls
- .borrowDeviceAt() `EXTRACTED`
- .recordDamagedReturnAt() `EXTRACTED`
- .reportFixedDeviceIncident() `EXTRACTED`
- .returnDeviceHealthyAt() `EXTRACTED`
- .findDeviceLost() `EXTRACTED`
- .importUsersFromFile() `EXTRACTED`
- .markBorrowLost() `EXTRACTED`
- .unlock3StrikeAccount() `EXTRACTED`
- .updateDevice() `EXTRACTED`
- .returnIncidentToPending() `EXTRACTED`
- .resolveIncident() `EXTRACTED`
- .createUser() `EXTRACTED`
- .updateUser() `EXTRACTED`
- .saveCategory() `EXTRACTED`
- .withdrawIncident() `EXTRACTED`
- .markOverdueTicketsAt() `EXTRACTED`
- .createDevice() `EXTRACTED`
- .disposeLostDevice() `EXTRACTED`
- .resetPassword() `EXTRACTED`
- .rejectDisposeAndReinspect() `EXTRACTED`
- *…and 12 more `calls` connection(s) not listed (lowest-degree first to go)*

### contains
- AuditLog.java `EXTRACTED`

### imports
- ThietbiqnuApplicationTests.java `EXTRACTED`
- IncidentService.java `EXTRACTED`
- UserService.java `EXTRACTED`
- ReportService.java `EXTRACTED`
- DeviceService.java `EXTRACTED`
- AuditLogPaginationRegressionTests.java `EXTRACTED`
- IncidentServiceReturnToPendingTests.java `EXTRACTED`
- BorrowService.java `EXTRACTED`
- ImageRetentionService.java `EXTRACTED`
- PasswordResetService.java `EXTRACTED`
- InventoryService.java `EXTRACTED`
- ReportAdminController.java `EXTRACTED`
- ReportServicePaginationTests.java `EXTRACTED`
- ConfigService.java `EXTRACTED`
- RepositoryQueryTests.java `EXTRACTED`
- AuthService.java `EXTRACTED`
- AuditLogRepository.java `EXTRACTED`

### method
- .getLogId() `EXTRACTED`
- .getAction() `EXTRACTED`
- .getDetails() `EXTRACTED`
- .AuditLog() `EXTRACTED`
- .onCreate() `EXTRACTED`
- .getUserCode() `EXTRACTED`
- .getUser() `EXTRACTED`
- .getTimestamp() `EXTRACTED`

### references
- [User](User.md) `EXTRACTED`
- [AuditLogRepository](AuditLogRepository.md) `EXTRACTED`
- jakarta.persistence.Entity `EXTRACTED`
- jakarta.persistence.Table `EXTRACTED`
- lombok.Getter `EXTRACTED`
- lombok.NoArgsConstructor `EXTRACTED`
- lombok.Setter `EXTRACTED`
- .searchWithFilters() `EXTRACTED`
- .findLostRelatedOrderByTimestampDesc() `EXTRACTED`
- .searchAuditLogs() `EXTRACTED`
- .findAllWithUserOrderByTimestampDesc() `EXTRACTED`
- .persistAndTrack() `EXTRACTED`

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*