package com.bmvll.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.bmvll.backend.dto.CountItem;
import com.bmvll.backend.dto.StatsResponse;
import com.bmvll.backend.model.Book;
import com.bmvll.backend.model.Category;
import com.bmvll.backend.model.Copy;
import com.bmvll.backend.model.CopyStatus;
import com.bmvll.backend.model.Loan;
import com.bmvll.backend.model.LoanStatus;
import com.bmvll.backend.model.User;
import com.bmvll.backend.model.UserRole;
import com.bmvll.backend.repository.BookRepository;
import com.bmvll.backend.repository.CategoryRepository;
import com.bmvll.backend.repository.CopyRepository;
import com.bmvll.backend.repository.LoanRepository;
import com.bmvll.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class StatsServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-15T12:00:00Z");

    @Mock
    private LoanRepository loanRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private CopyRepository copyRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StatsService statsService;

    @Test
    void getStats_calculaConteosRetrasosYAgrupaciones() {
        when(loanRepository.findAll()).thenReturn(List.of(
                loan("b1", "adult", LoanStatus.ACTIVE, days(3), null),
                loan("b1", "minor", LoanStatus.ACTIVE, days(-2), null),
                loan("b1", "legacy", LoanStatus.RETURNED, days(-5), days(-5)),
                loan("b2", "minor", LoanStatus.RETURNED, days(-10), days(-5))));
        when(bookRepository.findAll()).thenReturn(List.of(
                Book.builder().id("b1").title("Rayuela").categoryId("c1").active(true).build(),
                Book.builder().id("b2").title("Trilce").categoryId("c2").active(false).build()));
        when(categoryRepository.findAll()).thenReturn(List.of(
                new Category("c1", "Novela", null, true),
                new Category("c2", "Poesía", null, true),
                new Category("c3", "Historia", null, true)));
        when(userRepository.findAll()).thenReturn(List.of(
                User.builder().id("adult").role(UserRole.MEMBER).minor(false).build(),
                User.builder().id("minor").role(UserRole.MEMBER).minor(true).build(),
                User.builder().id("legacy").role(UserRole.MEMBER).build(),
                User.builder().id("staff").role(UserRole.ADMIN).build()));
        when(copyRepository.findAll()).thenReturn(List.of(
                Copy.builder().id("x1").status(CopyStatus.AVAILABLE).build(),
                Copy.builder().id("x2").status(CopyStatus.LOANED).build()));

        StatsResponse stats = statsService.getStats(NOW);

        assertEquals(4, stats.totalLoans());
        assertEquals(2, stats.activeLoans());
        assertEquals(1, stats.overdueLoans());
        assertEquals(1, stats.returnedOnTime());
        assertEquals(1, stats.returnedLate());
        assertEquals(3.5, stats.averageDelayDays());
        assertEquals(List.of(new CountItem("Rayuela", 3), new CountItem("Trilce", 1)), stats.mostLoaned());
        assertEquals(List.of(new CountItem("Novela", 3), new CountItem("Poesía", 1)), stats.byCategory());
        assertEquals(List.of(new CountItem("Adulto", 2), new CountItem("Menor", 2)), stats.byMemberType());
        assertEquals(1, stats.totalBooks());
        assertEquals(2, stats.totalCopies());
        assertEquals(1, stats.availableCopies());
        assertEquals(3, stats.totalMembers());
    }

    @Test
    void getStats_sinDatos_devuelveCeros() {
        StatsResponse stats = statsService.getStats(NOW);

        assertEquals(0, stats.totalLoans());
        assertEquals(0.0, stats.averageDelayDays());
        assertEquals(List.of(new CountItem("Adulto", 0), new CountItem("Menor", 0)), stats.byMemberType());
    }

    private static Instant days(long offset) {
        return NOW.plus(Duration.ofDays(offset));
    }

    private static Loan loan(String bookId, String userId, LoanStatus status, Instant due, Instant returned) {
        return Loan.builder().bookId(bookId).userId(userId).status(status).dueDate(due).returnDate(returned).build();
    }
}
