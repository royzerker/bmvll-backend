package com.bmvll.backend.dto;

import java.time.Duration;
import java.time.Instant;

import com.bmvll.backend.model.Book;
import com.bmvll.backend.model.Copy;
import com.bmvll.backend.model.Loan;
import com.bmvll.backend.model.LoanStatus;
import com.bmvll.backend.model.User;
import com.bmvll.backend.service.LoanReminder;

public record LoanResponse(
        String id,
        String copyId,
        String bookId,
        String userId,
        String librarianId,
        Instant loanDate,
        Instant dueDate,
        Instant returnDate,
        LoanStatus status,
        String notes,
        String bookTitle,
        String inventoryCode,
        String memberName,
        String memberDocument,
        boolean memberMinor,
        long daysOverdue,
        String whatsappUrl) {

    /** OVERDUE no se guarda: se calcula al consultar (ACTIVE con dueDate vencida). */
    public static LoanResponse from(Loan loan, Book book, Copy copy, User member, Instant now) {
        LoanStatus status = loan.getStatus() == LoanStatus.ACTIVE && loan.getDueDate().isBefore(now)
                ? LoanStatus.OVERDUE
                : loan.getStatus();

        Instant end = loan.getReturnDate() != null ? loan.getReturnDate() : now;
        long daysOverdue = loan.getDueDate() != null && end.isAfter(loan.getDueDate())
                ? Duration.between(loan.getDueDate(), end).toDays()
                : 0;

        boolean memberMinor = member != null && Boolean.TRUE.equals(member.getMinor());

        String whatsappUrl = null;
        if ((status == LoanStatus.ACTIVE || status == LoanStatus.OVERDUE)
                && member != null && book != null && loan.getDueDate() != null) {
            whatsappUrl = LoanReminder.whatsappUrl(member, book.getTitle(), loan.getDueDate());
        }

        return new LoanResponse(
                loan.getId(),
                loan.getCopyId(),
                loan.getBookId(),
                loan.getUserId(),
                loan.getLibrarianId(),
                loan.getLoanDate(),
                loan.getDueDate(),
                loan.getReturnDate(),
                status,
                loan.getNotes(),
                book == null ? null : book.getTitle(),
                copy == null ? null : copy.getInventoryCode(),
                fullName(member),
                member == null ? null : member.getDocumentNumber(),
                memberMinor,
                daysOverdue,
                whatsappUrl);
    }

    private static String fullName(User member) {
        if (member == null) {
            return null;
        }
        String firstName = member.getFirstName() == null ? "" : member.getFirstName();
        String lastName = member.getLastName() == null ? "" : member.getLastName();
        return (firstName + " " + lastName).trim();
    }
}
