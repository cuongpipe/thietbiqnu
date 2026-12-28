# IncidentTicket

> God node · 62 connections · `src/main/java/vn/qnu/edu/thietbiqnu/entity/IncidentTicket.java`

**Community:** [Community 2](Community_2.md)

## Connections by Relation

### calls
- .seedOldAndCurrent() `EXTRACTED`
- .returnIncidentToPendingChangesStatusAndClearsTechnician() `EXTRACTED`
- .returnIncidentToPendingStoresAuditLogWithPreviousTechnician() `EXTRACTED`
- .returnIncidentToPendingRejectsNonProcessingStatus() `EXTRACTED`
- .existsOtherPendingOrProcessingByDeviceId() `EXTRACTED`
- .returnIncidentToPendingBroadcastDoesNotLeakPreviousTechnician() `EXTRACTED`
- .ch5AiInventoryAndReportsWorkflow() `EXTRACTED`
- .uc09AndUc11DeviceLifecycleAndQrPdfExport() `EXTRACTED`
- .existsPendingOrProcessingByDeviceId() `EXTRACTED`
- .setUp() `EXTRACTED`

### contains
- IncidentTicket.java `EXTRACTED`

### imports
- ThietbiqnuApplicationTests.java `EXTRACTED`
- IncidentService.java `EXTRACTED`
- ImageRetentionServiceIntegrationTests.java `EXTRACTED`
- UserPortalController.java `EXTRACTED`
- ReportService.java `EXTRACTED`
- StorekeeperBorrowController.java `EXTRACTED`
- DeviceService.java `EXTRACTED`
- IncidentServiceReturnToPendingTests.java `EXTRACTED`
- ImageRetentionService.java `EXTRACTED`
- RepositoryQueryTests.java `EXTRACTED`
- IncidentImageServiceTests.java `EXTRACTED`
- IncidentImageService.java `EXTRACTED`
- TelegramService.java `EXTRACTED`
- IncidentTicketRepository.java `EXTRACTED`

### method
- .getIncidentId() `EXTRACTED`
- .getDevice() `EXTRACTED`
- .getImagePath() `EXTRACTED`
- .getStatus() `EXTRACTED`
- .getReporter() `EXTRACTED`
- .getTechnician() `EXTRACTED`
- .getResolvedImagePath() `EXTRACTED`
- .getDescription() `EXTRACTED`
- .getAdminReviewNote() `EXTRACTED`
- .onCreate() `EXTRACTED`
- .getReportTime() `EXTRACTED`
- .getResolutionNote() `EXTRACTED`
- .getResolvedTime() `EXTRACTED`

### references
- [User](User.md) `EXTRACTED`
- [Device](Device.md) `EXTRACTED`
- IncidentTicketRepository `EXTRACTED`
- .recordDamagedReturnAt() `EXTRACTED`
- .reportFixedDeviceIncident() `EXTRACTED`
- jakarta.persistence.Entity `EXTRACTED`
- jakarta.persistence.Table `EXTRACTED`
- lombok.Getter `EXTRACTED`
- lombok.NoArgsConstructor `EXTRACTED`
- lombok.Setter `EXTRACTED`
- .sendIncidentAlert() `EXTRACTED`
- .findByIdForUpdate() `EXTRACTED`
- .sendReinspectionAlert() `EXTRACTED`
- IncidentImageServiceTests `EXTRACTED`
- .findAllIncidents() `EXTRACTED`
- .sendIncidentAlertAfterCommit() `EXTRACTED`
- .recordDamagedReturn() `EXTRACTED`
- .findByReporterId() `EXTRACTED`
- .findIncidentsReportedBy() `EXTRACTED`
- .verifyAccess() `EXTRACTED`
- *…and 4 more `references` connection(s) not listed (lowest-degree first to go)*

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*