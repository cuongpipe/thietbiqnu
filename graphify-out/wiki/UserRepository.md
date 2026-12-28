# UserRepository

> God node · 80 connections · `src/main/java/vn/qnu/edu/thietbiqnu/repository/UserRepository.java`

**Community:** [Community 12](Community_12.md)

## Connections by Relation

### contains
- UserRepository.java `EXTRACTED`

### imports
- ThietbiqnuApplicationTests.java `EXTRACTED`
- IncidentService.java `EXTRACTED`
- ImageRetentionServiceIntegrationTests.java `EXTRACTED`
- UserService.java `EXTRACTED`
- PasswordResetConcurrencyTests.java `EXTRACTED`
- DeviceService.java `EXTRACTED`
- PasswordResetTests.java `EXTRACTED`
- IncidentServiceImageValidationTests.java `EXTRACTED`
- IncidentServiceReturnToPendingTests.java `EXTRACTED`
- BorrowService.java `EXTRACTED`
- ImageRetentionService.java `EXTRACTED`
- PasswordResetService.java `EXTRACTED`
- QrTokenTests.java `EXTRACTED`
- SecurityConfig.java `EXTRACTED`
- SecurityConfigLoginAttemptTests.java `EXTRACTED`
- InventoryService.java `EXTRACTED`
- PasswordResetServiceCommitEmailTests.java `EXTRACTED`
- UserServiceImportTests.java `EXTRACTED`
- ConfigService.java `EXTRACTED`
- IncidentServiceRollbackImageCleanupTests.java `EXTRACTED`
- *…and 9 more `imports` connection(s) not listed (lowest-degree first to go)*

### inherits
- org.springframework.data.jpa.repository.JpaRepository `EXTRACTED`

### method
- .findByUserCode() `EXTRACTED`
- .findByIdForUpdate() `EXTRACTED`
- .findByEmailIgnoreCase() `EXTRACTED`
- .findByResetTokenHashForUpdate() `EXTRACTED`
- .findByUserCodeForUpdate() `EXTRACTED`
- .findAllByUserCodeInIgnoreCase() `EXTRACTED`
- .findAllByEmailInIgnoreCase() `EXTRACTED`
- .searchUsers() `EXTRACTED`
- .findPenaltyAccountsByKeyword() `EXTRACTED`
- .findUsersWithMissingQrToken() `EXTRACTED`
- .findByResetTokenHash() `EXTRACTED`
- .existsByEmailIgnoreCase() `EXTRACTED`
- .existsByQrToken() `EXTRACTED`
- .existsByUserCodeIgnoreCase() `EXTRACTED`
- .countByBorrowLockedTrue() `EXTRACTED`

### references
- [User](User.md) `EXTRACTED`
- [ThietbiqnuApplicationTests](ThietbiqnuApplicationTests.md) `EXTRACTED`
- BorrowService `EXTRACTED`
- IncidentService `EXTRACTED`
- AuthService `EXTRACTED`
- DeviceService `EXTRACTED`
- UserService `EXTRACTED`
- ConfigService `EXTRACTED`
- QrTokenTests `EXTRACTED`
- PasswordResetService `EXTRACTED`
- AuditLogPaginationRegressionTests `EXTRACTED`
- IncidentServiceImageValidationTests `EXTRACTED`
- PasswordResetTests `EXTRACTED`
- RepositoryQueryTests `EXTRACTED`
- IncidentServiceRollbackImageCleanupTests `EXTRACTED`
- UserServiceValidationTests `EXTRACTED`
- SecurityConfig `EXTRACTED`
- BorrowTicketRepositoryReportFilteringTests `EXTRACTED`
- ImageRetentionServiceIntegrationTests `EXTRACTED`
- ImageRetentionService `EXTRACTED`
- *…and 14 more `references` connection(s) not listed (lowest-degree first to go)*

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*