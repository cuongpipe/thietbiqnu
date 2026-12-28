-- Migration: Them chi muc ghep (Status, DeadlineTime) cho Bang BorrowTickets
-- Dich vu ngam scheduledMarkOverdue() chay moi 30 giays truy van:
--   Status = 'Borrowing' AND DeadlineTime < now
-- Chi muc nay tang toc truy quan dat dau cho viec danh dau qua han.
-- Ap dung tren CSDB da cai dat, khong chay migration nay trong qua trinh task.

ALTER TABLE `BorrowTickets`
    ADD INDEX `idx_borrow_tickets_status_deadline` (`Status`, `DeadlineTime`);
