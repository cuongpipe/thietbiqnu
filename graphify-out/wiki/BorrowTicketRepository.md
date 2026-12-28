# BorrowTicketRepository

> God node · 53 connections · `src/main/java/vn/qnu/edu/thietbiqnu/repository/BorrowTicketRepository.java`

**Community:** [Community 1](Community_1.md)

## Connections by Relation

### contains
- BorrowTicketRepository.java `EXTRACTED`

### imports
- ThietbiqnuApplicationTests.java `EXTRACTED`
- IncidentService.java `EXTRACTED`
- GroqAiService.java `EXTRACTED`
- UserPortalController.java `EXTRACTED`
- ReportService.java `EXTRACTED`
- DeviceService.java `EXTRACTED`
- IncidentServiceImageValidationTests.java `EXTRACTED`
- IncidentServiceReturnToPendingTests.java `EXTRACTED`
- BorrowService.java `EXTRACTED`
- ReportServicePaginationTests.java `EXTRACTED`
- ConfigService.java `EXTRACTED`
- IncidentServiceRollbackImageCleanupTests.java `EXTRACTED`
- ReportServiceFilteringTests.java `EXTRACTED`
- ConfigServiceCategoryTests.java `EXTRACTED`
- GroqAiServiceLimitTests.java `EXTRACTED`

### inherits
- org.springframework.data.jpa.repository.JpaRepository `EXTRACTED`

### method
- .findAllWithDetailsForReport() `EXTRACTED`
- .findByIdForUpdate() `EXTRACTED`
- .findLostTicketsByBorrower() `EXTRACTED`
- .findAllOpenWithDetails() `EXTRACTED`
- .findAllWithDetailsForReportExport() `EXTRACTED`
- .existsByDevice_Category_CategoryIdAndStatusIn() `EXTRACTED`
- .existsByDevice_DeviceIdAndStatusIn() `EXTRACTED`
- .findOpenByDeviceId() `EXTRACTED`
- .findOpenTicketIdByDeviceId() `EXTRACTED`
- .findFirstLostByDeviceId() `EXTRACTED`
- .findByBorrowerIdWithDetails() `EXTRACTED`
- .findLateTicketsByBorrowerIds() `EXTRACTED`
- .existsByBorrower_UserIdAndStatusIn() `EXTRACTED`
- .existsOtherByBorrower_UserIdAndStatusInAndTicketIdNot() `EXTRACTED`
- .existsUnresolvedLostByBorrowerUserId() `EXTRACTED`
- .findDeviceIdByTicketId() `EXTRACTED`
- .findOverdueCandidateIds() `EXTRACTED`
- .findRoomIdsUsedInShift() `EXTRACTED`
- .countByStatus() `EXTRACTED`

### references
- [BorrowTicket](BorrowTicket.md) `EXTRACTED`
- [ThietbiqnuApplicationTests](ThietbiqnuApplicationTests.md) `EXTRACTED`
- BorrowService `EXTRACTED`
- IncidentService `EXTRACTED`
- DeviceService `EXTRACTED`
- ConfigService `EXTRACTED`
- ReportService `EXTRACTED`
- UserPortalController `EXTRACTED`
- IncidentServiceImageValidationTests `EXTRACTED`
- GroqAiService `EXTRACTED`
- IncidentServiceRollbackImageCleanupTests `EXTRACTED`
- BorrowTicketRepositoryReportFilteringTests `EXTRACTED`
- GroqAiServiceLimitTests `EXTRACTED`
- .newSvc() `EXTRACTED`
- ReportServicePaginationTests `EXTRACTED`
- ReportServiceFilteringTests `EXTRACTED`
- .GroqAiService() `EXTRACTED`

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*