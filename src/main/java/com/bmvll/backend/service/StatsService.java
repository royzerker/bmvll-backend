package com.bmvll.backend.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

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

/** Aggregates in memory: a municipal library's collections are small. */
@Service
public class StatsService {

    private static final int TOP_BOOKS = 5;

    private final LoanRepository loanRepository;
    private final BookRepository bookRepository;
    private final CopyRepository copyRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public StatsService(
            LoanRepository loanRepository,
            BookRepository bookRepository,
            CopyRepository copyRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository) {
        this.loanRepository = loanRepository;
        this.bookRepository = bookRepository;
        this.copyRepository = copyRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    public StatsResponse getStats(Instant now) {
        List<Loan> loans = loanRepository.findAll();
        // Inactive books stay in the map so their past loans keep a title and category.
        Map<String, Book> books = byId(bookRepository.findAll(), Book::getId);
        Map<String, Category> categories = byId(categoryRepository.findAll(), Category::getId);
        Map<String, User> users = byId(userRepository.findAll(), User::getId);
        List<Copy> copies = copyRepository.findAll();

        List<Loan> active = loans.stream()
                .filter(loan -> loan.getStatus() == LoanStatus.ACTIVE)
                .toList();
        List<Loan> overdue = active.stream()
                .filter(loan -> loan.getDueDate() != null && loan.getDueDate().isBefore(now))
                .toList();
        List<Loan> returned = loans.stream()
                .filter(loan -> loan.getStatus() == LoanStatus.RETURNED
                        && loan.getReturnDate() != null && loan.getDueDate() != null)
                .toList();
        List<Loan> returnedLate = returned.stream()
                .filter(loan -> loan.getReturnDate().isAfter(loan.getDueDate()))
                .toList();

        double averageDelay = Stream.concat(returnedLate.stream(), overdue.stream())
                .mapToLong(loan -> delayDays(loan, now))
                .average()
                .orElse(0);

        List<Book> loanedBooks = loans.stream()
                .map(loan -> books.get(loan.getBookId()))
                .filter(Objects::nonNull)
                .toList();

        // Grouped by id first so two books sharing a title are not merged.
        List<CountItem> mostLoaned = loanedBooks.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .map(entry -> new CountItem(entry.getKey().getTitle(), entry.getValue()))
                .sorted(byCountDesc())
                .limit(TOP_BOOKS)
                .toList();

        List<CountItem> byCategory = loanedBooks.stream()
                .map(book -> categories.get(book.getCategoryId()))
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Category::getName, Collectors.counting()))
                .entrySet().stream()
                .map(entry -> new CountItem(entry.getKey(), entry.getValue()))
                .sorted(byCountDesc())
                .toList();

        List<User> borrowers = loans.stream()
                .map(loan -> users.get(loan.getUserId()))
                .filter(Objects::nonNull)
                .toList();
        long minorLoans = borrowers.stream()
                .filter(user -> Boolean.TRUE.equals(user.getMinor()))
                .count();

        return new StatsResponse(
                loans.size(),
                active.size(),
                overdue.size(),
                returned.size() - returnedLate.size(),
                returnedLate.size(),
                Math.round(averageDelay * 10) / 10.0,
                mostLoaned,
                byCategory,
                List.of(new CountItem("Adulto", borrowers.size() - minorLoans), new CountItem("Menor", minorLoans)),
                books.values().stream().filter(Book::isActive).count(),
                copies.size(),
                copies.stream().filter(copy -> copy.getStatus() == CopyStatus.AVAILABLE).count(),
                users.values().stream().filter(user -> user.getRole() == UserRole.MEMBER).count());
    }

    private static long delayDays(Loan loan, Instant now) {
        Instant end = loan.getReturnDate() != null ? loan.getReturnDate() : now;
        return Duration.between(loan.getDueDate(), end).toDays();
    }

    private static Comparator<CountItem> byCountDesc() {
        return Comparator.comparingLong(CountItem::count).reversed()
                .thenComparing(CountItem::name, String.CASE_INSENSITIVE_ORDER);
    }

    private static <T> Map<String, T> byId(List<T> items, Function<T, String> id) {
        return items.stream().collect(Collectors.toMap(id, Function.identity()));
    }
}
